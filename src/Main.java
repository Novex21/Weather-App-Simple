// Entry point: starts the Swing application
public class Main {
    public static void main(String[] args) {
        new SimpleWeatherApp().start();
    }
}

// Application: builds the Swing UI, handles user actions, and renders data
class SimpleWeatherApp {
    // --- UI components ---
    private javax.swing.JFrame frame;
    private javax.swing.JTextField locationField;
    private javax.swing.JButton fetchButton;
    private javax.swing.JComboBox<String> tempUnit;
    private javax.swing.JComboBox<String> windUnit;
    private javax.swing.JTextArea outputArea;
    private javax.swing.DefaultListModel<String> historyModel = new javax.swing.DefaultListModel<>();

    // --- Configuration ---
    private String apiKey = "Your API KEY"; // paste your key here

    // Launch on the Event Dispatch Thread (EDT)
    public void start() {
        javax.swing.SwingUtilities.invokeLater(this::initUI);
    }

    // Build window, layout, and widgets
    private void initUI() {
        frame = new javax.swing.JFrame("Simple Weather (Weatherstack)");
        frame.setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(560, 600);

        java.awt.BorderLayout layout = new java.awt.BorderLayout(8, 8);
        frame.setLayout(layout);

        // Top controls: location input, fetch button, and unit selectors
        javax.swing.JPanel top = new javax.swing.JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));
        locationField = new javax.swing.JTextField(18);
        fetchButton = new javax.swing.JButton("Fetch");
        tempUnit = new javax.swing.JComboBox<>(new String[] {"C", "F"});
        windUnit = new javax.swing.JComboBox<>(new String[] {"m/s", "mph"});
        top.add(new javax.swing.JLabel("Location:"));
        top.add(locationField);
        top.add(fetchButton);
        top.add(new javax.swing.JLabel("Temp:"));
        top.add(tempUnit);
        top.add(new javax.swing.JLabel("Wind:"));
        top.add(windUnit);
        frame.add(top, java.awt.BorderLayout.NORTH);

        // Center output: multi-line area for formatted results
        outputArea = new javax.swing.JTextArea();
        outputArea.setEditable(false);
        outputArea.setLineWrap(true);
        outputArea.setWrapStyleWord(true);
        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(outputArea);
        frame.add(scroll, java.awt.BorderLayout.CENTER);

        // Right: history list of recent queries
        javax.swing.JList<String> historyList = new javax.swing.JList<>(historyModel);
        javax.swing.JScrollPane historyScroll = new javax.swing.JScrollPane(historyList);
        historyScroll.setPreferredSize(new java.awt.Dimension(200, 0));
        frame.add(historyScroll, java.awt.BorderLayout.EAST);

        // Background based on time of day (morning/afternoon/evening/night)
        updateBackgroundByTime(frame.getContentPane());

        // Actions: handlers for fetch and unit changes
        fetchButton.addActionListener(e -> fetchWeather());
        locationField.addActionListener(e -> fetchWeather());
        tempUnit.addActionListener(e -> renderLast());
        windUnit.addActionListener(e -> renderLast());

        // Update background every 5 minutes to reflect time changes
        javax.swing.Timer backgroundTimer = new javax.swing.Timer(300000, e -> updateBackgroundByTime(frame.getContentPane()));
        backgroundTimer.start();

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // Holds the most recently fetched weather result
    private volatile WeatherData lastData;

    // Fetch current weather in a background thread and update UI on the EDT
    private void fetchWeather() {
        String q = locationField.getText().trim();
        if (q.isEmpty()) {
            showError("Please enter a location.");
            return;
        }
        fetchButton.setEnabled(false);
        new Thread(() -> {
            try {
                WeatherData data = WeatherApi.fetchCurrent(apiKey, q);
                lastData = data;
                addHistory(String.format("%s | %s", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date()), q));
                javax.swing.SwingUtilities.invokeLater(this::renderLast);
            } catch (Exception ex) {
                javax.swing.SwingUtilities.invokeLater(() -> showError("Failed: " + ex.getMessage()));
            } finally {
                javax.swing.SwingUtilities.invokeLater(() -> fetchButton.setEnabled(true));
            }
        }).start();
    }

    // Render the latest data with unit conversions; shows a note if forecast is unavailable on Free plan
    private void renderLast() {
        if (lastData == null) return;
        String tUnit = (String) tempUnit.getSelectedItem();
        String wUnit = (String) windUnit.getSelectedItem();

        double temp = lastData.temperatureC;
        if ("F".equals(tUnit)) temp = cToF(temp);

        double wind = lastData.windMs;
        if ("mph".equals(wUnit)) wind = msToMph(wind);

        StringBuilder sb = new StringBuilder();
        sb.append(iconFor(lastData.conditionDesc)).append("  ").append(lastData.location).append('\n');
        sb.append("Temp: ").append(String.format(java.util.Locale.US, "%.1f °%s", temp, tUnit)).append('\n');
        sb.append("Humidity: ").append(lastData.humidity).append(" %\n");
        sb.append("Wind: ").append(String.format(java.util.Locale.US, "%.1f %s", wind, wUnit)).append('\n');
        sb.append("Conditions: ").append(lastData.conditionDesc).append('\n');

        // Forecast display (requires Weatherstack Pro plan)
        if (lastData.forecast != null && !lastData.forecast.isEmpty()) {
            sb.append("\nForecast (next):\n");
            for (ForecastEntry f : lastData.forecast) {
                double ft = f.tempC;
                if ("F".equals(tUnit)) ft = cToF(ft);
                sb.append(" - ").append(f.time).append(" | ").append(iconFor(f.desc)).append(" ")
                        .append(String.format(java.util.Locale.US, "%.1f °%s", ft, tUnit))
                        .append(" | ").append(f.desc).append('\n');
            }
        } else {
            sb.append("\nNo forecast data available (Weatherstack free plan).\n");
        }

        outputArea.setText(sb.toString());
    }

    // Keep a bounded list of recent queries
    private void addHistory(String entry) {
        // keep last ~20 items
        if (historyModel.size() >= 20) historyModel.remove(0);
        historyModel.addElement(entry);
    }

    // Show error dialogs for user-visible failures
    private void showError(String msg) {
        javax.swing.JOptionPane.showMessageDialog(frame, msg, "Error", javax.swing.JOptionPane.ERROR_MESSAGE);
    }

    // Compute and apply a background color based on current local time
    private void updateBackgroundByTime(java.awt.Container c) {
        int h = java.time.LocalTime.now().getHour();
        java.awt.Color bg;
        if (h >= 6 && h < 12) bg = new java.awt.Color(240, 248, 255); // Morning - very light blue
        else if (h >= 12 && h < 17) bg = new java.awt.Color(230, 245, 255); // Afternoon - light blue
        else if (h >= 17 && h < 20) bg = new java.awt.Color(255, 240, 220); // Evening - light orange/peach
        else bg = new java.awt.Color(245, 245, 250); // Night - very light gray

        setBackgroundRecursive(c, bg);
    }

    // Recursively set background on common Swing components and containers
    private void setBackgroundRecursive(java.awt.Component comp, java.awt.Color bg) {
        comp.setBackground(bg);
        if (comp instanceof javax.swing.JTextArea) {
            ((javax.swing.JTextArea) comp).setOpaque(true);
        }
        if (comp instanceof javax.swing.JList) {
            ((javax.swing.JList<?>) comp).setOpaque(true);
        }
        if (comp instanceof javax.swing.JPanel) {
            ((javax.swing.JPanel) comp).setOpaque(true);
        }
        if (comp instanceof javax.swing.JScrollPane) {
            ((javax.swing.JScrollPane) comp).getViewport().setBackground(bg);
            ((javax.swing.JScrollPane) comp).setOpaque(true);
        }
        if (comp instanceof java.awt.Container) {
            for (java.awt.Component child : ((java.awt.Container) comp).getComponents()) {
                setBackgroundRecursive(child, bg);
            }
        }
    }

    // Map simple condition keywords to emoji icons for display
    private static String iconFor(String desc) {
        String d = desc == null ? "" : desc.toLowerCase();
        if (d.contains("sun") || d.contains("clear")) return "☀️";
        if (d.contains("cloud")) return "☁️";
        if (d.contains("rain") || d.contains("drizzle")) return "🌧️";
        if (d.contains("snow")) return "❄️";
        if (d.contains("thunder") || d.contains("storm")) return "⛈️";
        if (d.contains("mist") || d.contains("fog")) return "🌫️";
        return "🌤️";
    }

    // Unit conversions
    private static double cToF(double c) { return (c * 9.0 / 5.0) + 32.0; }
    private static double msToMph(double ms) { return ms * 2.237; }
}

// API client: minimal HTTP + string-based JSON parsing for Weatherstack
class WeatherApi {
    public static WeatherData fetchCurrent(String apiKey, String query) throws Exception {
        // Weatherstack current weather endpoint
        // http://api.weatherstack.com/current?access_key=KEY&query=City
        String url = "http://api.weatherstack.com/current?access_key=" +
                java.net.URLEncoder.encode(apiKey, java.nio.charset.StandardCharsets.UTF_8) +
                "&query=" + java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8);

        String body = httpGet(url);
        if (body == null || body.isEmpty()) throw new RuntimeException("Empty response");
        // Basic error detection
        if (body.contains("\"success\":false") || body.contains("\"error\"")) {
            throw new RuntimeException("API error: " + extract(body, "\"info\":\"", "\""));
        }

        WeatherData data = new WeatherData();
        data.location = extract(body, "\"name\":\"", "\"");
        if (data.location == null || data.location.isEmpty()) data.location = query;
        data.temperatureC = extractDouble(body, "\"temperature\":");
        data.humidity = (int) extractDouble(body, "\"humidity\":");
        data.windMs = kphToMs(extractDouble(body, "\"wind_speed\":")); // Weatherstack uses kph
        data.conditionDesc = extractFromArray(body, "weather_descriptions");
        // Note: Forecast requires Pro plan. This app only calls the current endpoint.
        data.forecast = new java.util.ArrayList<>();
        return data;
    }

    private static String httpGet(String url) throws Exception {
        java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
        java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                .uri(java.net.URI.create(url)).GET().build();
        java.net.http.HttpResponse<String> res = client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) throw new RuntimeException("HTTP " + res.statusCode());
        return res.body();
    }

    // String helpers: tiny JSON extraction without a full parser
    private static String extract(String json, String start, String end) {
        int i = json.indexOf(start);
        if (i < 0) return null;
        i += start.length();
        int j = json.indexOf(end, i);
        if (j < 0) return null;
        return json.substring(i, j);
    }

    private static String extractFromArray(String json, String key) {
        int k = json.indexOf('"' + key + '"');
        if (k < 0) return null;
        int lb = json.indexOf('[', k);
        int rb = json.indexOf(']', lb + 1);
        if (lb < 0 || rb < 0) return null;
        int q1 = json.indexOf('"', lb + 1);
        int q2 = json.indexOf('"', q1 + 1);
        if (q1 < 0 || q2 < 0 || q2 > rb) return null;
        return json.substring(q1 + 1, q2);
    }

    private static double extractDouble(String json, String key) {
        int k = json.indexOf(key);
        if (k < 0) return Double.NaN;
        k += key.length();
        int end = k;
        while (end < json.length() && "-+.0123456789".indexOf(json.charAt(end)) >= 0) end++;
        try { return Double.parseDouble(json.substring(k, end)); } catch (Exception e) { return Double.NaN; }
    }

    private static double kphToMs(double kph) { return kph / 3.6; }
}

// Data models for current weather and optional forecast entries
class WeatherData {
    String location;
    double temperatureC;
    int humidity;
    double windMs;
    String conditionDesc;
    java.util.List<ForecastEntry> forecast;
}

class ForecastEntry {
    String time;
    double tempC;
    String desc;
}
