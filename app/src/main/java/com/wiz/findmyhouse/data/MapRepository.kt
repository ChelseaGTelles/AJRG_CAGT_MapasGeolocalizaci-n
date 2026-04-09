package com.wiz.findmyhouse.data

import com.wiz.findmyhouse.model.AddressSuggestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.net.URLEncoder

class MapRepository(private val client: OkHttpClient) {
    private val apiKey = "eyJvcmciOiI1YjNjZTM1OTc4NTExMTAwMDFjZjYyNDgiLCJpZCI6ImYwMmU3NzZhZmMyMjRjNzk5NDFhZWRkNDExM2IwNWVlIiwiaCI6Im11cm11cjY0In0="

    suspend fun searchAddress(query: String): List<AddressSuggestion> = withContext(Dispatchers.IO) {
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=5&q=${URLEncoder.encode(query, "UTF-8")}"
        try {
            val resp = client.newCall(Request.Builder().url(url).header("User-Agent", "FindMyHouseApp").build()).execute()
            val json = org.json.JSONArray(resp.body.string())
            buildList {
                for (i in 0 until json.length()) {
                    val item = json.getJSONObject(i)
                    add(AddressSuggestion(item.getString("display_name"), GeoPoint(item.getDouble("lat"), item.getDouble("lon"))))
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun fetchRoute(origin: GeoPoint, dest: GeoPoint): List<GeoPoint> = withContext(Dispatchers.IO) {
        val url = "https://api.openrouteservice.org/v2/directions/driving-car?api_key=$apiKey&start=${origin.longitude},${origin.latitude}&end=${dest.longitude},${dest.latitude}"
        try {
            val resp = client.newCall(Request.Builder().url(url).build()).execute()
            if (!resp.isSuccessful) return@withContext emptyList()
            val coords = JSONObject(resp.body.string()).getJSONArray("features").getJSONObject(0).getJSONObject("geometry").getJSONArray("coordinates")
            buildList {
                for (i in 0 until coords.length()) {
                    val p = coords.getJSONArray(i)
                    add(GeoPoint(p.getDouble(1), p.getDouble(0)))
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
