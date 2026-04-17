/**
 * Weather App — script.js
 *
 * Uses the Open-Meteo geocoding + forecast APIs.
 * No API key required.
 *
 * Geocoding: https://geocoding-api.open-meteo.com/v1/search
 * Forecast:  https://api.open-meteo.com/v1/forecast
 */

// ── WMO Weather Interpretation Codes ────────────────────────────────────────
const WMO_CODES = {
  0: { desc: "Clear Sky", icon: "☀️" },
  1: { desc: "Mainly Clear", icon: "🌤️" },
  2: { desc: "Partly Cloudy", icon: "⛅" },
  3: { desc: "Overcast", icon: "☁️" },
  45: { desc: "Foggy", icon: "🌫️" },
  48: { desc: "Rime Fog", icon: "🌫️" },
  51: { desc: "Light Drizzle", icon: "🌦️" },
  53: { desc: "Moderate Drizzle", icon: "🌦️" },
  55: { desc: "Dense Drizzle", icon: "🌧️" },
  61: { desc: "Slight Rain", icon: "🌧️" },
  63: { desc: "Moderate Rain", icon: "🌧️" },
  65: { desc: "Heavy Rain", icon: "🌧️" },
  71: { desc: "Slight Snowfall", icon: "🌨️" },
  73: { desc: "Moderate Snowfall", icon: "❄️" },
  75: { desc: "Heavy Snowfall", icon: "❄️" },
  77: { desc: "Snow Grains", icon: "🌨️" },
  80: { desc: "Slight Rain Showers", icon: "🌦️" },
  81: { desc: "Moderate Rain Showers", icon: "🌧️" },
  82: { desc: "Violent Rain Showers", icon: "⛈️" },
  85: { desc: "Slight Snow Showers", icon: "🌨️" },
  86: { desc: "Heavy Snow Showers", icon: "❄️" },
  95: { desc: "Thunderstorm", icon: "⛈️" },
  96: { desc: "Thunderstorm w/ Slight Hail", icon: "⛈️" },
  99: { desc: "Thunderstorm w/ Heavy Hail", icon: "⛈️" },
};

// ── DOM references ───────────────────────────────────────────────────────────
const cityInput   = document.getElementById("city-input");
const searchBtn   = document.getElementById("search-btn");
const errorMsg    = document.getElementById("error-msg");
const weatherCard = document.getElementById("weather-card");
const loadingEl   = document.getElementById("loading");

// ── Event listeners ──────────────────────────────────────────────────────────
searchBtn.addEventListener("click", handleSearch);

cityInput.addEventListener("keydown", (e) => {
  if (e.key === "Enter") handleSearch();
});

// ── Search handler ───────────────────────────────────────────────────────────
async function handleSearch() {
  const city = cityInput.value.trim();
  if (!city) {
    showError("Please enter a city name.");
    return;
  }
  await fetchWeather(city);
}

// ── Main fetch flow ──────────────────────────────────────────────────────────
async function fetchWeather(city) {
  showLoading(true);
  hideError();
  hideWeatherCard();

  try {
    // 1. Geocoding — city name → coordinates
    const geoUrl =
      `https://geocoding-api.open-meteo.com/v1/search` +
      `?name=${encodeURIComponent(city)}&count=1&language=en&format=json`;

    const geoRes = await fetch(geoUrl);
    if (!geoRes.ok) throw new Error("Geocoding request failed.");

    const geoData = await geoRes.json();
    if (!geoData.results || geoData.results.length === 0) {
      throw new Error(`City "${city}" not found. Please try a different name.`);
    }

    const { latitude, longitude, name, country, admin1 } = geoData.results[0];

    // 2. Forecast — coordinates → current weather
    const weatherUrl =
      `https://api.open-meteo.com/v1/forecast` +
      `?latitude=${latitude}&longitude=${longitude}` +
      `&current=temperature_2m,apparent_temperature,relative_humidity_2m,` +
      `windspeed_10m,visibility,weathercode` +
      `&temperature_unit=celsius&windspeed_unit=kmh&timezone=auto`;

    const weatherRes = await fetch(weatherUrl);
    if (!weatherRes.ok) throw new Error("Weather request failed.");

    const weatherData = await weatherRes.json();
    const current = weatherData.current;

    if (!current) throw new Error("No current weather data available.");

    // 3. Render
    renderWeather({
      city: name,
      region: admin1 || "",
      country,
      temperature: Math.round(current.temperature_2m),
      feelsLike: Math.round(current.apparent_temperature),
      humidity: current.relative_humidity_2m,
      windSpeed: Math.round(current.windspeed_10m),
      visibility: current.visibility != null
        ? (current.visibility / 1000).toFixed(1)
        : null,
      weatherCode: current.weathercode,
      time: current.time,
    });
  } catch (err) {
    showError(err.message || "An unexpected error occurred. Please try again.");
  } finally {
    showLoading(false);
  }
}

// ── Render weather card ──────────────────────────────────────────────────────
function renderWeather(data) {
  const wmo = WMO_CODES[data.weatherCode] || { desc: "Unknown", icon: "🌡️" };

  document.getElementById("city-name").textContent = data.city;
  document.getElementById("country-name").textContent =
    [data.region, data.country].filter(Boolean).join(", ");

  document.getElementById("weather-icon").textContent = wmo.icon;
  document.getElementById("temperature").textContent = data.temperature;
  document.getElementById("weather-desc").textContent = wmo.desc;

  document.getElementById("feels-like").textContent = `${data.feelsLike}°C`;
  document.getElementById("humidity").textContent   = `${data.humidity}%`;
  document.getElementById("wind-speed").textContent = `${data.windSpeed} km/h`;
  document.getElementById("visibility").textContent = data.visibility != null
    ? `${data.visibility} km`
    : "N/A";

  const updated = new Date(data.time);
  document.getElementById("last-updated").textContent =
    `Updated: ${updated.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}`;

  weatherCard.classList.remove("hidden");
}

// ── UI helpers ───────────────────────────────────────────────────────────────
function showLoading(show) {
  loadingEl.classList.toggle("hidden", !show);
}

function showError(message) {
  errorMsg.textContent = message;
  errorMsg.classList.remove("hidden");
}

function hideError() {
  errorMsg.classList.add("hidden");
}

function hideWeatherCard() {
  weatherCard.classList.add("hidden");
}
