
package edu.virginia.cs4720.fdu5py.data.repository

import android.util.Log
import edu.virginia.cs4720.fdu5py.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class NearbyPlace(
    val id: String,
    val name: String,
    val category: String,
    val latitude: Double,
    val longitude: Double
)

class GeoapifyRepository {

    suspend fun findNearby(
        latitude: Double,
        longitude: Double
    ): List<NearbyPlace> = withContext(Dispatchers.IO) {

        val apiKey = BuildConfig.GEOAPIFY_API_KEY

        require(apiKey.isNotBlank()) {
            "Geoapify API key is missing. Check local.properties."
        }

        val categories = listOf(
            "catering.cafe",
            "education.library",
            "entertainment.museum",
            "leisure.park"
        ).joinToString(",")

        // Geoapify expects longitude FIRST, latitude SECOND.
        val filter = "circle:$longitude,$latitude,3000"
        val bias = "proximity:$longitude,$latitude"

        val url = URL(
            "https://api.geoapify.com/v2/places" +
                    "?categories=$categories" +
                    "&filter=$filter" +
                    "&bias=$bias" +
                    "&limit=35" +
                    "&apiKey=" +
                    URLEncoder.encode(apiKey, "UTF-8")
        )

        val connection =
            url.openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10000
            connection.readTimeout = 12000

            val status = connection.responseCode

            if (status !in 200..299) {
                val details = connection.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?.take(300)
                    ?: "No additional details"

                throw IllegalStateException(
                    "Geoapify HTTP $status: $details"
                )
            }

            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            val features = JSONObject(response)
                .getJSONArray("features")

            val places = mutableListOf<NearbyPlace>()

            for (i in 0 until features.length()) {
                val feature = features.getJSONObject(i)
                val properties =
                    feature.optJSONObject("properties") ?: continue

                val geometry =
                    feature.optJSONObject("geometry") ?: continue

                val coordinates =
                    geometry.optJSONArray("coordinates") ?: continue

                if (coordinates.length() < 2) continue

                val name = properties.optString("name")
                if (name.isBlank()) continue

                val placeLat = coordinates.getDouble(1)
                val placeLon = coordinates.getDouble(0)

                val placeCategories =
                    properties.optJSONArray("categories")

                val categoryNames = mutableListOf<String>()

                if (placeCategories != null) {
                    for (j in 0 until placeCategories.length()) {
                        categoryNames.add(
                            placeCategories.optString(j)
                        )
                    }
                }

                val category = when {
                    categoryNames.any {
                        it.startsWith("catering.cafe")
                    } -> "Café"

                    categoryNames.any {
                        it.startsWith("education.library")
                    } -> "Library"

                    categoryNames.any {
                        it.startsWith("entertainment.museum")
                    } -> "Museum"

                    categoryNames.any {
                        it.startsWith("leisure.park")
                    } -> "Park"

                    else -> continue
                }

                places.add(
                    NearbyPlace(
                        id = properties.optString(
                            "place_id",
                            "$placeLat,$placeLon"
                        ),
                        name = name,
                        category = category,
                        latitude = placeLat,
                        longitude = placeLon
                    )
                )
            }

            Log.d(
                "AnchorPlaces",
                "Geoapify returned ${places.size} places"
            )

            places.distinctBy { it.id }

        } finally {
            connection.disconnect()
        }
    }
}

