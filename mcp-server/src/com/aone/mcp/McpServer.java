package com.aone.mcp;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MCP server (stdio transport, newline-delimited JSON-RPC 2.0) exposing the Aone REST API as tools.
 *
 * Environment:
 *   AONE_API    base URL of the backend (default http://localhost:8080)
 *   AONE_TOKEN  optional bearer token; otherwise the assistant calls the "login" tool
 */
public class McpServer {
    private static final String DEFAULT_PROTOCOL = "2024-11-05";

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String base = System.getenv().getOrDefault("AONE_API", "http://localhost:8080").replaceAll("/+$", "");
    private String token = System.getenv("AONE_TOKEN");
    private final List<Map<String, Object>> tools = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        System.setOut(System.err); // stdout belongs to the protocol; stray prints must not corrupt it
        McpServer s = new McpServer();
        s.registerTools();
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String line;
        while ((line = in.readLine()) != null) {
            if (line.isBlank()) continue;
            String reply = s.handle(line);
            if (reply != null) out.println(reply);
        }
    }

    // ---------------- JSON-RPC ----------------
    String handle(String line) {
        Object id = null;
        try {
            Map<String, Object> req = Json.obj(Json.parse(line));
            if (req == null) return error(null, -32600, "Invalid request");
            id = req.get("id");
            String method = String.valueOf(req.get("method"));
            Map<String, Object> params = Json.obj(req.get("params"));
            if (params == null) params = new LinkedHashMap<>();

            switch (method) {
                case "initialize": {
                    Object pv = params.get("protocolVersion");
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("protocolVersion", pv instanceof String ? pv : DEFAULT_PROTOCOL);
                    r.put("capabilities", Map.of("tools", Map.of()));
                    r.put("serverInfo", Map.of("name", "aone-mcp", "version", "1.0.0"));
                    r.put("instructions", "Tools for Aone: browse vendors and menus, order food/groceries, "
                            + "book local rides and intercity seats. Call login first for anything that needs an account. "
                            + "Always confirm vendor, items, address and total with the user before place_order, "
                            + "book_ride or book_intercity_trip.");
                    return result(id, r);
                }
                case "ping":
                    return result(id, Map.of());
                case "tools/list":
                    return result(id, Map.of("tools", tools));
                case "tools/call":
                    return result(id, callTool(String.valueOf(params.get("name")),
                            Json.obj(params.get("arguments")) == null ? Map.of() : Json.obj(params.get("arguments"))));
                default:
                    if (method.startsWith("notifications/")) return null; // no reply to notifications
                    return error(id, -32601, "Method not found: " + method);
            }
        } catch (Exception e) {
            return error(id, -32700, "Bad request: " + e.getMessage());
        }
    }

    private static String result(Object id, Object result) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("jsonrpc", "2.0");
        m.put("id", id);
        m.put("result", result);
        return Json.write(m);
    }

    private static String error(Object id, int code, String msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("jsonrpc", "2.0");
        m.put("id", id);
        m.put("error", Map.of("code", code, "message", msg));
        return Json.write(m);
    }

    // ---------------- tools ----------------
    private void tool(String name, String description, String schemaJson) {
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("name", name);
        t.put("description", description);
        t.put("inputSchema", Json.parse(schemaJson));
        tools.add(t);
    }

    private void registerTools() {
        String empty = "{\"type\":\"object\",\"properties\":{}}";
        tool("login", "Log in to Aone with phone and password. Required before orders, rides or bookings.",
                "{\"type\":\"object\",\"properties\":{\"phone\":{\"type\":\"string\"},\"password\":{\"type\":\"string\"}},\"required\":[\"phone\",\"password\"]}");
        tool("search_vendors", "Search restaurants, grocery stores and shops. Optionally filter by type FOOD, GROCERY or SHOP.",
                "{\"type\":\"object\",\"properties\":{\"query\":{\"type\":\"string\"},\"type\":{\"type\":\"string\",\"enum\":[\"FOOD\",\"GROCERY\",\"SHOP\"]}}}");
        tool("get_menu", "List the available products/menu items of a vendor, with product ids and prices (INR).",
                "{\"type\":\"object\",\"properties\":{\"vendor_id\":{\"type\":\"integer\"}},\"required\":[\"vendor_id\"]}");
        tool("place_order", "Place a delivery order. Charges the customer's order total (items + Rs 30 delivery). Confirm with the user first.",
                "{\"type\":\"object\",\"properties\":{\"vendor_id\":{\"type\":\"integer\"},\"address\":{\"type\":\"string\"},"
                + "\"items\":{\"type\":\"array\",\"items\":{\"type\":\"object\",\"properties\":{\"product_id\":{\"type\":\"integer\"},\"qty\":{\"type\":\"integer\",\"minimum\":1}},\"required\":[\"product_id\",\"qty\"]}}},"
                + "\"required\":[\"vendor_id\",\"address\",\"items\"]}");
        tool("list_orders", "List the logged-in customer's orders with their current status.", empty);
        tool("track_order", "Get the current status and details of one order.",
                "{\"type\":\"object\",\"properties\":{\"order_id\":{\"type\":\"integer\"}},\"required\":[\"order_id\"]}");
        tool("estimate_ride_fare", "Estimate the fare for a local ride. Vehicle is BIKE, AUTO or CAR. No login needed.",
                "{\"type\":\"object\",\"properties\":{\"distance_km\":{\"type\":\"number\"},\"vehicle\":{\"type\":\"string\",\"enum\":[\"BIKE\",\"AUTO\",\"CAR\"]}},\"required\":[\"distance_km\",\"vehicle\"]}");
        tool("book_ride", "Book a local ride. Confirm pickup, dropoff and fare with the user first.",
                "{\"type\":\"object\",\"properties\":{\"pickup\":{\"type\":\"string\"},\"dropoff\":{\"type\":\"string\"},\"distance_km\":{\"type\":\"number\"},\"vehicle\":{\"type\":\"string\",\"enum\":[\"BIKE\",\"AUTO\",\"CAR\"]}},\"required\":[\"pickup\",\"dropoff\",\"distance_km\",\"vehicle\"]}");
        tool("list_rides", "List the logged-in customer's rides with status.", empty);
        tool("search_intercity_trips", "Search intercity departures by origin, destination and optional date (yyyy-MM-dd).",
                "{\"type\":\"object\",\"properties\":{\"origin\":{\"type\":\"string\"},\"destination\":{\"type\":\"string\"},\"date\":{\"type\":\"string\"}}}");
        tool("book_intercity_trip", "Book seats (1-6) on an intercity trip. Confirm trip and price with the user first.",
                "{\"type\":\"object\",\"properties\":{\"trip_id\":{\"type\":\"integer\"},\"seats\":{\"type\":\"integer\",\"minimum\":1,\"maximum\":6}},\"required\":[\"trip_id\",\"seats\"]}");
        tool("list_bookings", "List the logged-in customer's intercity bookings.", empty);
    }

    private Map<String, Object> callTool(String name, Map<String, Object> a) {
        try {
            String text;
            switch (name) {
                case "login": {
                    Map<String, Object> r = Json.obj(Json.parse(send("POST", "/api/auth/login",
                            Json.write(Map.of("phone", str(a, "phone"), "password", str(a, "password"))), false)));
                    token = String.valueOf(r.get("token"));
                    text = "Logged in as " + Json.obj(r.get("user")).get("name");
                    break;
                }
                case "search_vendors":
                    text = send("GET", "/api/vendors?q=" + enc(opt(a, "query")) + "&type=" + enc(opt(a, "type")), null, false);
                    break;
                case "get_menu":
                    text = send("GET", "/api/vendors/" + num(a, "vendor_id") + "/products", null, false);
                    break;
                case "place_order": {
                    List<Object> lines = new ArrayList<>();
                    List<Object> in = Json.list(a.get("items"));
                    if (in == null || in.isEmpty()) throw new IllegalArgumentException("items must be a non-empty array");
                    for (Object o : in) {
                        Map<String, Object> m = Json.obj(o);
                        lines.add(Map.of("productId", num(m, "product_id"), "qty", num(m, "qty")));
                    }
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("vendorId", num(a, "vendor_id"));
                    body.put("address", str(a, "address"));
                    body.put("items", lines);
                    text = send("POST", "/api/orders", Json.write(body), true);
                    break;
                }
                case "list_orders":
                    text = send("GET", "/api/orders", null, true);
                    break;
                case "track_order":
                    text = send("GET", "/api/orders/" + num(a, "order_id"), null, true);
                    break;
                case "estimate_ride_fare":
                    text = send("POST", "/api/rides/estimate", Json.write(Map.of(
                            "distanceKm", dbl(a, "distance_km"), "vehicle", str(a, "vehicle"))), false);
                    break;
                case "book_ride":
                    text = send("POST", "/api/rides", Json.write(Map.of("pickup", str(a, "pickup"), "dropoff", str(a, "dropoff"),
                            "distanceKm", dbl(a, "distance_km"), "vehicle", str(a, "vehicle"))), true);
                    break;
                case "list_rides":
                    text = send("GET", "/api/rides", null, true);
                    break;
                case "search_intercity_trips":
                    text = send("GET", "/api/trips?origin=" + enc(opt(a, "origin")) + "&destination=" + enc(opt(a, "destination"))
                            + (opt(a, "date").isEmpty() ? "" : "&date=" + enc(opt(a, "date"))), null, false);
                    break;
                case "book_intercity_trip":
                    text = send("POST", "/api/trips/" + num(a, "trip_id") + "/book",
                            Json.write(Map.of("seats", num(a, "seats"))), true);
                    break;
                case "list_bookings":
                    text = send("GET", "/api/bookings", null, true);
                    break;
                default:
                    return toolResult("Unknown tool: " + name, true);
            }
            return toolResult(text, false);
        } catch (Exception e) {
            return toolResult("Error: " + e.getMessage(), true);
        }
    }

    private static Map<String, Object> toolResult(String text, boolean isError) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("content", List.of(Map.of("type", "text", "text", text)));
        r.put("isError", isError);
        return r;
    }

    // ---------------- HTTP + argument helpers ----------------
    private String send(String method, String path, String body, boolean auth) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json");
        if (auth) {
            if (token == null || token.isBlank()) throw new IllegalStateException("Not logged in. Call the login tool first.");
            b.header("Authorization", "Bearer " + token);
        }
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        HttpResponse<String> res = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() >= 400) {
            String msg = res.body();
            try { Object e = Json.obj(Json.parse(res.body())).get("error"); if (e != null) msg = e.toString(); } catch (Exception ignored) { }
            throw new IllegalStateException("HTTP " + res.statusCode() + ": " + msg);
        }
        return res.body();
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private static String opt(Map<String, Object> a, String k) { Object v = a.get(k); return v == null ? "" : v.toString(); }

    private static String str(Map<String, Object> a, String k) {
        Object v = a.get(k);
        if (v == null || v.toString().isBlank()) throw new IllegalArgumentException("Missing required argument: " + k);
        return v.toString();
    }

    private static long num(Map<String, Object> a, String k) {
        Object v = a.get(k);
        if (!(v instanceof Number)) throw new IllegalArgumentException("Argument " + k + " must be a number");
        return ((Number) v).longValue();
    }

    private static double dbl(Map<String, Object> a, String k) {
        Object v = a.get(k);
        if (!(v instanceof Number)) throw new IllegalArgumentException("Argument " + k + " must be a number");
        return ((Number) v).doubleValue();
    }
}
