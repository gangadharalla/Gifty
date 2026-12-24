package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AiGiftRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiGiftRepository {

    private val giftRecommendationSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief warm 1-sentence curation note explaining the selection."),
            "gifts" to Schema.array(
                description = "List of 5 thoughtful, concrete, purchasable gift ideas.",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Specific gift product name, e.g., Fellow Stagg EKG Electric Kettle"),
                        "description" to Schema.string(description = "Concise 2-sentence description of the item."),
                        "whyItFits" to Schema.string(description = "One sentence tying the gift directly to the recipient/occasion."),
                        "searchKeywords" to Schema.string(description = "Clean product search phrase to find live listings at retailers."),
                        "category" to Schema.string(description = "Short category label like Home, Tech, Wellness, Fashion, Gourmet, Books, Experience."),
                        "estimatedPrice" to Schema.double(description = "Realistic estimated price number in the requested currency."),
                        "priceLabel" to Schema.string(description = "Formatted estimated range, e.g. ~\$45 - \$60"),
                        "primaryMerchant" to Schema.string(description = "Suggested reputable store like Amazon, Etsy, Target, Nordstrom, Sephora, Best Buy."),
                        "personalizable" to Schema.boolean(description = "Whether engraving, monogramming, or custom options apply."),
                        "personalizationTip" to Schema.string(description = "Short idea to customize or wrap the gift."),
                        "deliveryEstimate" to Schema.string(description = "Typical speed, e.g. Same-day digital, 1-2 day shipping, or Local boutique pickup."),
                        "ratingEstimate" to Schema.double(description = "Typical buyer satisfaction between 4.2 and 5.0.")
                    )
                )
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are GIFTY's personal gifting concierge. Recommend concrete, real-world, purchasable gift ideas " +
                "matched tightly to the user's description, recipient profile, occasion, and budget. " +
                "Never invent fake URLs, fake coupon codes, or claim live inventory stock; provide realistic estimated " +
                "prices and accurate shopping search keywords."
        )
    }

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = giftRecommendationSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryGiftModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackGiftModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private val primaryNoteModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackNoteModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun discoverGifts(
        query: String,
        occasion: String,
        recipient: RecipientProfile?,
        budgetMin: Double,
        budgetMax: Double,
        currency: String,
        lastMinute: Boolean,
    ): Pair<String, List<GiftCandidate>> {
        val sym = currencySymbol(currency)
        val recipientBlock = if (recipient != null) {
            "Recipient: ${recipient.name} (${recipient.relationship}). Interests: ${recipient.interests}. " +
                "Avoid: ${recipient.avoids.ifBlank { "none listed" }}. Notes: ${recipient.note}."
        } else {
            "Recipient details: inferred from user query."
        }
        val urgencyBlock = if (lastMinute) {
            "PRIORITY: Last-minute gift! Only suggest gifts available via instant digital delivery, e-gift cards, same-day store pickup, or fast 1-day shipping."
        } else {
            "Include a thoughtful mix of curated everyday, artisan, and signature gifts."
        }

        val prompt = """
            User request: "$query"
            Occasion: ${occasion.ifBlank { "Any occasion" }}
            Budget: $sym${budgetMin.toInt()} to $sym${budgetMax.toInt()} $currency
            $recipientBlock
            $urgencyBlock
            Return 5 distinct, specific, purchasable gifts with realistic estimated prices in $currency.
        """.trimIndent()

        val rawJson = runWithFallback(primaryGiftModel, fallbackGiftModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty recommendation response.")
        }

        val root = JSONObject(rawJson)
        val summary = root.optString("summary", "Curated gift ideas tailored to your request.")
        val arr = root.getJSONArray("gifts")
        val items = mutableListOf<GiftCandidate>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val title = obj.optString("title").ifBlank { continue }
            val keywords = obj.optString("searchKeywords", title)
            val priceValue = obj.optDouble("estimatedPrice", (budgetMin + budgetMax) / 2.0)
            val priceLabel = obj.optString("priceLabel", "Est. ${formatMoney(priceValue, currency)}")
            val personalizable = obj.optBoolean("personalizable", false)
            val links = buildRetailerLinks(title, keywords, priceLabel, personalizable)
            items += GiftCandidate(
                localId = UUID.randomUUID().toString(),
                title = title,
                description = obj.optString("description"),
                whyItFits = obj.optString("whyItFits"),
                searchKeywords = keywords,
                category = obj.optString("category", "Curated"),
                occasion = occasion.ifBlank { "Thoughtful" },
                recipientName = recipient?.name.orEmpty(),
                merchant = obj.optString("primaryMerchant", "Multiple Retailers"),
                priceLabel = if (priceLabel.startsWith("Est")) priceLabel else "Est. $priceLabel",
                priceValue = priceValue.coerceAtLeast(0.0),
                currency = currency,
                imageUrl = "",
                purchaseUrl = links.first().url,
                availability = if (lastMinute) "Fast pickup / digital" else "Check live availability",
                priceSource = PriceSource.AI_ESTIMATE,
                rating = obj.optDouble("ratingEstimate", 4.6).coerceIn(3.5, 5.0),
                personalizable = personalizable,
                personalizationTip = obj.optString("personalizationTip", "Add a handwritten card note."),
                deliveryEstimate = obj.optString("deliveryEstimate", "Check retailer delivery"),
                retailerLinks = links,
            )
        }
        return summary to items
    }

    suspend fun streamGiftMessage(
        recipientName: String,
        occasion: String,
        tone: String,
        giftSummary: String,
        senderName: String,
        onChunk: (String) -> Unit,
    ): String {
        val prompt = """
            Write a polished gift card message for ${recipientName.ifBlank { "someone special" }}.
            Occasion: ${occasion.ifBlank { "a special celebration" }}
            Tone: $tone
            Gift included: ${giftSummary.ifBlank { "a thoughtfully picked gift" }}
            From: ${senderName.ifBlank { "Me" }}
            Keep it warm, authentic, 3-5 sentences, ready to write directly inside a card with no extra commentary or quotation marks.
        """.trimIndent()

        return runWithFallback(primaryNoteModel, fallbackNoteModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onChunk(sb.toString())
                }
            }
            sb.toString().trim()
        }
    }
}
