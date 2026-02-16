package org.example.openai.cleanup.practice;

import java.util.HashMap;
import java.util.Map;

/**
 * PRACTICE EXERCISE: Configuration Parser
 *
 * This code parses configuration from strings in various formats.
 * Find issues and refactor using appropriate patterns.
 *
 * Consider: Strategy, Factory, Builder patterns
 */
public class LegacyConfigParser {

    public static Map<String, Object> lastParsedConfig = null;

    public Map<String, Object> parseConfig(String format, String input) {
        Map<String, Object> config = new HashMap<>();

        if (format.equals("properties")) {
            // Parse Java properties format: key=value\nkey2=value2
            String[] lines = input.split("\n");
            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue; // Skip empty lines and comments
                }
                int eqIndex = line.indexOf("=");
                if (eqIndex == -1) {
                    System.out.println("Warning: Invalid line: " + line);
                    continue;
                }
                String key = line.substring(0, eqIndex).trim();
                String value = line.substring(eqIndex + 1).trim();

                // Try to parse as number
                try {
                    if (value.contains(".")) {
                        config.put(key, Double.parseDouble(value));
                    } else {
                        config.put(key, Integer.parseInt(value));
                    }
                } catch (NumberFormatException e) {
                    // Check for boolean
                    if (value.equalsIgnoreCase("true")) {
                        config.put(key, true);
                    } else if (value.equalsIgnoreCase("false")) {
                        config.put(key, false);
                    } else {
                        config.put(key, value); // String
                    }
                }
            }

        } else if (format.equals("json")) {
            // Super simple JSON parser (DON'T DO THIS IN PRODUCTION!)
            input = input.trim();
            if (!input.startsWith("{") || !input.endsWith("}")) {
                throw new RuntimeException("Invalid JSON: must be object");
            }
            input = input.substring(1, input.length() - 1); // Remove braces

            // Split by comma (this is very naive!)
            String[] pairs = input.split(",");
            for (String pair : pairs) {
                pair = pair.trim();
                if (pair.isEmpty()) continue;

                int colonIndex = pair.indexOf(":");
                if (colonIndex == -1) {
                    System.out.println("Warning: Invalid pair: " + pair);
                    continue;
                }

                String key = pair.substring(0, colonIndex).trim();
                String value = pair.substring(colonIndex + 1).trim();

                // Remove quotes from key
                if (key.startsWith("\"") && key.endsWith("\"")) {
                    key = key.substring(1, key.length() - 1);
                }

                // Parse value
                if (value.startsWith("\"") && value.endsWith("\"")) {
                    config.put(key, value.substring(1, value.length() - 1));
                } else if (value.equals("true")) {
                    config.put(key, true);
                } else if (value.equals("false")) {
                    config.put(key, false);
                } else if (value.equals("null")) {
                    config.put(key, null);
                } else {
                    try {
                        if (value.contains(".")) {
                            config.put(key, Double.parseDouble(value));
                        } else {
                            config.put(key, Integer.parseInt(value));
                        }
                    } catch (NumberFormatException e) {
                        config.put(key, value);
                    }
                }
            }

        } else if (format.equals("yaml")) {
            // Very basic YAML (just key: value, no nesting)
            String[] lines = input.split("\n");
            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int colonIndex = line.indexOf(":");
                if (colonIndex == -1) {
                    System.out.println("Warning: Invalid line: " + line);
                    continue;
                }

                String key = line.substring(0, colonIndex).trim();
                String value = line.substring(colonIndex + 1).trim();

                // YAML type inference
                if (value.isEmpty()) {
                    config.put(key, null);
                } else if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("yes")) {
                    config.put(key, true);
                } else if (value.equalsIgnoreCase("false") || value.equalsIgnoreCase("no")) {
                    config.put(key, false);
                } else {
                    try {
                        if (value.contains(".")) {
                            config.put(key, Double.parseDouble(value));
                        } else {
                            config.put(key, Integer.parseInt(value));
                        }
                    } catch (NumberFormatException e) {
                        // Remove quotes if present
                        if ((value.startsWith("\"") && value.endsWith("\"")) ||
                            (value.startsWith("'") && value.endsWith("'"))) {
                            value = value.substring(1, value.length() - 1);
                        }
                        config.put(key, value);
                    }
                }
            }

        } else if (format.equals("env")) {
            // Parse .env format: KEY=value (with export prefix support)
            String[] lines = input.split("\n");
            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                // Remove 'export ' prefix if present
                if (line.startsWith("export ")) {
                    line = line.substring(7);
                }

                int eqIndex = line.indexOf("=");
                if (eqIndex == -1) {
                    continue;
                }

                String key = line.substring(0, eqIndex).trim();
                String value = line.substring(eqIndex + 1).trim();

                // Remove quotes
                if ((value.startsWith("\"") && value.endsWith("\"")) ||
                    (value.startsWith("'") && value.endsWith("'"))) {
                    value = value.substring(1, value.length() - 1);
                }

                // ENV files are always strings
                config.put(key, value);
            }

        } else {
            throw new RuntimeException("Unknown format: " + format);
        }

        lastParsedConfig = config;
        return config;
    }

    // Validate config against schema - more mess
    public boolean validateConfig(Map<String, Object> config, String schemaType) {
        if (schemaType.equals("database")) {
            if (!config.containsKey("host")) return false;
            if (!config.containsKey("port")) return false;
            if (!config.containsKey("database")) return false;
            Object port = config.get("port");
            if (!(port instanceof Integer)) return false;
            int portNum = (Integer) port;
            if (portNum < 1 || portNum > 65535) return false;
            return true;
        } else if (schemaType.equals("redis")) {
            if (!config.containsKey("host")) return false;
            if (!config.containsKey("port")) return false;
            return true;
        } else if (schemaType.equals("api")) {
            if (!config.containsKey("url")) return false;
            if (!config.containsKey("apiKey")) return false;
            return true;
        }
        return false;
    }

    public static void main(String[] args) {
        LegacyConfigParser parser = new LegacyConfigParser();

        // Test properties format
        String propsInput = """
            # Database config
            host=localhost
            port=5432
            database=myapp
            debug=true
            timeout=30.5
            """;
        System.out.println("Properties: " + parser.parseConfig("properties", propsInput));

        // Test JSON format
        String jsonInput = """
            {"host": "localhost", "port": 5432, "enabled": true}
            """;
        System.out.println("JSON: " + parser.parseConfig("json", jsonInput));

        // Test YAML format
        String yamlInput = """
            host: localhost
            port: 5432
            debug: yes
            name: 'my app'
            """;
        System.out.println("YAML: " + parser.parseConfig("yaml", yamlInput));

        // Test validation
        Map<String, Object> dbConfig = parser.parseConfig("properties", propsInput);
        System.out.println("Valid DB config: " + parser.validateConfig(dbConfig, "database"));
    }
}
