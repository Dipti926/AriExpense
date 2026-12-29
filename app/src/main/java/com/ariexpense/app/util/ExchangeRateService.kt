package com.ariexpense.app.util

import com.ariexpense.app.data.settings.SupportedCurrencies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Fetches live foreign exchange rates relative to the selected base currency
 * using the keyless public ExchangeRate-API endpoint, with offline safety.
 */
object ExchangeRateService {
    suspend fun fetchRates(baseCurrencyCode: String): Result<Map<String, Double>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = baseCurrencyCode.uppercase()
            val url = URL("https://open.er-api.com/v6/latest/$base")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use(BufferedReader::readText).orEmpty()
            conn.disconnect()
            if (code !in 200..299) {
                error("Rate refresh failed (HTTP $code)")
            }
            val root = JSONObject(body)
            val ratesObj = root.optJSONObject("rates") ?: error("Missing rates payload")
            val result = linkedMapOf<String, Double>()
            SupportedCurrencies.all.forEach { option ->
                val v = ratesObj.optDouble(option.code, Double.NaN)
                if (!v.isNaN() && v > 0.0) {
                    result[option.code] = v
                }
            }
            result[base] = 1.0
            require(result.size >= 2) { "No supported currency rates returned" }
            result
        }
    }
}
