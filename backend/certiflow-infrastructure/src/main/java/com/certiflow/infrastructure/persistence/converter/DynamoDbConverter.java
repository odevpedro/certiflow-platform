package com.certiflow.infrastructure.persistence.converter;

import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DynamoDbConverter {

    private DynamoDbConverter() {}

    public static String getString(Map<String, AttributeValue> item, String key) {
        AttributeValue value = item.get(key);
        return value != null && value.s() != null ? value.s() : null;
    }

    public static String getString(Map<String, AttributeValue> item, String key, String defaultValue) {
        String value = getString(item, key);
        return value != null ? value : defaultValue;
    }

    public static Integer getInt(Map<String, AttributeValue> item, String key) {
        AttributeValue value = item.get(key);
        if (value != null && value.n() != null) {
            return Integer.parseInt(value.n());
        }
        return null;
    }

    public static int getInt(Map<String, AttributeValue> item, String key, int defaultValue) {
        Integer value = getInt(item, key);
        return value != null ? value : defaultValue;
    }

    public static Long getLong(Map<String, AttributeValue> item, String key) {
        AttributeValue value = item.get(key);
        if (value != null && value.n() != null) {
            return Long.parseLong(value.n());
        }
        return null;
    }

    public static long getLong(Map<String, AttributeValue> item, String key, long defaultValue) {
        Long value = getLong(item, key);
        return value != null ? value : defaultValue;
    }

    public static Double getDouble(Map<String, AttributeValue> item, String key) {
        AttributeValue value = item.get(key);
        if (value != null && value.n() != null) {
            return Double.parseDouble(value.n());
        }
        return null;
    }

    public static Boolean getBoolean(Map<String, AttributeValue> item, String key) {
        AttributeValue value = item.get(key);
        return value != null ? value.bool() : null;
    }

    public static boolean getBoolean(Map<String, AttributeValue> item, String key, boolean defaultValue) {
        Boolean value = getBoolean(item, key);
        return value != null ? value : defaultValue;
    }

    public static Instant getInstant(Map<String, AttributeValue> item, String key) {
        String value = getString(item, key);
        return value != null ? Instant.parse(value) : null;
    }

    public static List<String> getStringList(Map<String, AttributeValue> item, String key) {
        AttributeValue value = item.get(key);
        if (value == null || !value.hasL()) {
            return new ArrayList<>();
        }
        List<String> result = new ArrayList<>();
        for (AttributeValue av : value.l()) {
            if (av.s() != null) {
                result.add(av.s());
            }
        }
        return result;
    }

    public static Map<String, Object> getDetails(Map<String, AttributeValue> item, String key) {
        AttributeValue value = item.get(key);
        if (value == null || !value.hasM()) {
            return new HashMap<>();
        }
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<String, AttributeValue> entry : value.m().entrySet()) {
            result.put(entry.getKey(), attributeValueToObject(entry.getValue()));
        }
        return result;
    }

    public static List<Map<String, AttributeValue>> getListOfMaps(Map<String, AttributeValue> item, String key) {
        AttributeValue value = item.get(key);
        if (value == null || !value.hasL()) {
            return new ArrayList<>();
        }
        List<Map<String, AttributeValue>> result = new ArrayList<>();
        for (AttributeValue av : value.l()) {
            if (av.hasM()) {
                result.add(av.m());
            }
        }
        return result;
    }

    public static AttributeValue toAttributeValue(Object value) {
        if (value == null) {
            return AttributeValue.fromNul(true);
        } else if (value instanceof String s) {
            return AttributeValue.fromS(s);
        } else if (value instanceof Number n) {
            return AttributeValue.fromN(n.toString());
        } else if (value instanceof Boolean b) {
            return AttributeValue.fromBool(b);
        } else if (value instanceof Instant instant) {
            return AttributeValue.fromS(instant.toString());
        } else if (value instanceof Enum<?> e) {
            return AttributeValue.fromS(e.name());
        } else if (value instanceof List<?> list) {
            return AttributeValue.fromL(list.stream().map(DynamoDbConverter::toAttributeValue).toList());
        } else if (value instanceof Map<?, ?> map) {
            Map<String, AttributeValue> attrMap = new HashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                attrMap.put(entry.getKey().toString(), toAttributeValue(entry.getValue()));
            }
            return AttributeValue.fromM(attrMap);
        } else {
            return AttributeValue.fromS(value.toString());
        }
    }

    private static Object attributeValueToObject(AttributeValue av) {
        if (av.s() != null) return av.s();
        if (av.n() != null) {
            String n = av.n();
            if (n.contains(".")) return Double.parseDouble(n);
            return Long.parseLong(n);
        }
        if (av.bool() != null) return av.bool();
        if (av.hasM()) {
            Map<String, Object> result = new HashMap<>();
            for (Map.Entry<String, AttributeValue> entry : av.m().entrySet()) {
                result.put(entry.getKey(), attributeValueToObject(entry.getValue()));
            }
            return result;
        }
        if (av.hasL()) {
            return av.l().stream().map(DynamoDbConverter::attributeValueToObject).toList();
        }
        return null;
    }
}
