package com.example.weatherapp

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.*
import okhttp3.*
import org.json.JSONObject
import java.io.IOException

class MainActivity : AppCompatActivity() {

    private val apiKey = "59a084f7bb5197cd3c16ae996fd7eaa5"
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val rootLayout = findViewById<LinearLayout>(R.id.rootLayout)
        val cityInput = findViewById<AutoCompleteTextView>(R.id.cityInput)
        val getWeatherBtn = findViewById<Button>(R.id.getWeatherBtn)
        val currentLocationBtn = findViewById<Button>(R.id.currentLocationBtn)
        val resultText = findViewById<TextView>(R.id.resultText)
        val loading = findViewById<ProgressBar>(R.id.loading)

        cityInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) {
                val query = s.toString()
                if (query.length >= 2) {
                    fetchCitySuggestions(query, cityInput)
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        cityInput.setOnItemClickListener { parent, _, position, _ ->
            val selected = parent.getItemAtPosition(position).toString()
            cityInput.setText(selected.split(" ")[0])
        }

        getWeatherBtn.setOnClickListener {
            val city = cityInput.text.toString()

            if (city.isEmpty()) {
                resultText.text = "Please enter a city"
                return@setOnClickListener
            }

            loading.visibility = View.VISIBLE
            getWeather(city, resultText, loading, rootLayout)
        }

        currentLocationBtn.setOnClickListener {
            getCurrentLocation(resultText, loading, rootLayout)
        }
    }

    private fun getCurrentLocation(
        resultText: TextView,
        loading: ProgressBar,
        rootLayout: LinearLayout
    ) {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                1
            )
            return
        }

        loading.visibility = View.VISIBLE

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val lat = location.latitude
                val lon = location.longitude

                val url =
                    "https://api.openweathermap.org/data/2.5/weather?lat=$lat&lon=$lon&appid=$apiKey&units=metric"

                val client = OkHttpClient()
                val request = Request.Builder().url(url).build()

                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        runOnUiThread {
                            loading.visibility = View.GONE
                            resultText.text = "Location error: ${e.message}"
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        val data = response.body?.string()
                        
                        if (data == null) {
                            runOnUiThread {
                                loading.visibility = View.GONE
                                resultText.text = "Error: Empty response"
                            }
                            return
                        }

                        try {
                            val json = JSONObject(data)
                            val main = json.getJSONObject("main")
                            val temp = main.getString("temp")
                            val weatherArray = json.getJSONArray("weather")
                            val weatherDescription = weatherArray.getJSONObject(0).getString("description")
                            val city = json.getString("name")

                            runOnUiThread {
                                loading.visibility = View.GONE

                                resultText.text = """
                                    📍 Current Location: $city
                                    🌡️ Temperature: $temp°C
                                    🌤️ Condition: $weatherDescription
                                """.trimIndent()

                                updateBackground(weatherDescription, rootLayout)
                            }
                        } catch (e: Exception) {
                            runOnUiThread {
                                loading.visibility = View.GONE
                                resultText.text = "Error parsing data"
                            }
                        }
                    }
                })
            } else {
                runOnUiThread {
                    loading.visibility = View.GONE
                    resultText.text = "Could not get current location. Make sure GPS is on."
                }
            }
        }
    }

    private fun getWeather(city: String, resultText: TextView, loading: ProgressBar, rootLayout: LinearLayout) {
        val url =
            "https://api.openweathermap.org/data/2.5/weather?q=$city&appid=$apiKey&units=metric"

        val client = OkHttpClient()
        val request = Request.Builder().url(url).build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    loading.visibility = View.GONE
                    resultText.text = "Failed to load data"
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val data = response.body?.string()
                
                if (data == null) {
                    runOnUiThread {
                        loading.visibility = View.GONE
                        resultText.text = "Error: Empty response"
                    }
                    return
                }
                
                try {
                    val json = JSONObject(data)

                    if (json.has("main")) {
                        val main = json.getJSONObject("main")
                        val temp = main.getString("temp")
                        val weatherArray = json.getJSONArray("weather")
                        val weatherDescription = weatherArray.getJSONObject(0).getString("description")

                        runOnUiThread {
                            loading.visibility = View.GONE
                            resultText.text = """
                                🌍 City: $city
                                🌡️ Temperature: $temp°C
                                🌤️ Condition: $weatherDescription
                            """.trimIndent()
                            
                            updateBackground(weatherDescription, rootLayout)
                        }
                    } else {
                        runOnUiThread {
                            loading.visibility = View.GONE
                            resultText.text = "City not found"
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        loading.visibility = View.GONE
                        resultText.text = "Error parsing data"
                    }
                }
            }
        })
    }

    private fun fetchCitySuggestions(query: String, cityInput: AutoCompleteTextView) {
        val url = "https://wft-geo-db.p.rapidapi.com/v1/geo/cities?namePrefix=$query&limit=5"

        val client = OkHttpClient()
        val request = Request.Builder()
            .url(url)
            .addHeader("X-RapidAPI-Key", "381a43a038msh84959ee5c705982p1f7df4jsn6ef1a078bb51")
            .addHeader("X-RapidAPI-Host", "wft-geo-db.p.rapidapi.com")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}

            override fun onResponse(call: Call, response: Response) {
                val data = response.body?.string() ?: return
                val json = JSONObject(data)
                if (!json.has("data")) return
                val citiesArray = json.getJSONArray("data")

                val suggestions = ArrayList<String>()

                for (i in 0 until citiesArray.length()) {
                    val city = citiesArray.getJSONObject(i).getString("city")
                    val country = citiesArray.getJSONObject(i).getString("countryCode")
                    suggestions.add("$city ($country)")
                }

                runOnUiThread {
                    val adapter = ArrayAdapter(
                        this@MainActivity,
                        android.R.layout.simple_dropdown_item_1line,
                        suggestions
                    )
                    cityInput.setAdapter(adapter)
                    cityInput.showDropDown()
                }
            }
        })
    }

    private fun updateBackground(weatherDescription: String, rootLayout: LinearLayout) {
        // Background is now a gradient handled by drawable. 
        // We can still tint or change it if we want, but keeping the gradient for now.
    }
}
