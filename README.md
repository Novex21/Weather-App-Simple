## Simple Weather App (Swing + Weatherstack)

A minimal Java Swing desktop app to fetch and display weather for a given location using the Weatherstack API. Supports Celsius/Fahrenheit and m/s or mph for wind. Keeps a short local search history and adapts background tint by time of day.

### Features
- **Current weather**: temperature, humidity, wind speed, conditions
- **Units**: toggle temperature (C/F) and wind (m/s, mph)
- **Search history**: last ~20 queries
- **Adaptive UI**: subtle background changes based on time of day
- **Forecast (optional)**: requires Weatherstack **Pro (paid) plan**; with the Free plan the app will not receive forecast data and will display a note accordingly.

### Requirements
- **Java 11+** (uses `java.net.http` client)
- A **Weatherstack API key**
  - Free plan: current weather only
  - Pro (paid) plan: includes forecast endpoints

### Get an API key
1. Create an account on Weatherstack: `https://weatherstack.com/`
2. Copy your `access_key` from the dashboard.

### Configure the API key
Edit the line in `src/Main.java` inside `SimpleWeatherApp`:
```java
private String apiKey = "YOUR_KEY_HERE"; // paste your key here
```

### Run (IntelliJ IDEA)
- Open the project in IDEA.
- Ensure SDK is Java 11+.
- Run the `Main` class. The Swing window will appear.

### Run from terminal
From the project root:
```bash
# Compile (outputs to ./out)
javac -d out src/Main.java

# Run
java -cp out Main
```

### Usage
- Enter a city name (e.g., "London", "San Francisco"), then press Enter or click Fetch.
- Switch units using the combo boxes; the displayed values update immediately.
- Recent searches appear on the right.
- If you are on the Free plan, forecast data will not be available; on Pro, the app can display forecast when the API returns it.

### Notes and limitations
- Weatherstack Free plan does not include forecast data; the app will show a message when it is unavailable.
- Error messages (e.g., invalid key, quota exceeded, network issues) are shown in a dialog.
- Network calls run off the UI thread; controls re-enable after completion.

### Project structure
- `src/Main.java` — app code (UI, API client, simple JSON parsing helpers)
- `out/` — compiled classes (when using the compile command above)

### Privacy
- Your API key is stored locally in source code for development. Consider externalizing via environment variables or config files before sharing the repo.

