package factory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AttributePayloadBuilder {

    public static Map<String, Object> buildSavePayload(Map<String, String> row) {
        String dataType = row.get("dataType");

        // unique key + amTerm every run (avoids 6061)
        String uniqueKey = makeUnique(row.get("key"));

        Map<String, Object> body = new HashMap<>();
        body.put("key", uniqueKey);
        body.put("amTerm", uniqueKey); // same as key
        body.put("description", row.get("description"));
        body.put("sourceName", row.get("sourceName"));
        body.put("parentId", null);
        body.put("dataType", dataType);
        body.put("operatorResolver", dataType);
        body.put("category", row.get("category"));
        body.put("type", row.get("type"));
        body.put("label", Collections.singletonList(row.get("label")));
        body.put("supportedOperators", getOperatorsFor(dataType));
        body.put("tags", null);
        body.put("sampleValues", Collections.singletonList(row.get("sampleValues")));
        body.put("options", null);
        body.put("operatorCategoryMapping", null);
        return body;
    }

    /** Excel key + timestamp → unique, e.g. auto_city_01_1739876543210 */
    private static String makeUnique(String baseKey) {
        String base = (baseKey == null || baseKey.isBlank()) ? "auto_attr" : baseKey.trim();
        return base + "_" + System.currentTimeMillis();
    }

    private static List<Map<String, Object>> getOperatorsFor(String dataType) {
        switch (dataType.toUpperCase()) {
            case "STRING":
                return stringOperators();
            case "NUMBER":
                return numberOperators();
            case "BOOLEAN":
                return booleanOperators();
            default:
                throw new RuntimeException("No operators mapped for dataType: " + dataType);
        }
    }

    private static List<Map<String, Object>> stringOperators() {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(op("EQ", "=", "TEXT", null, "STRING"));
        list.add(op("NEQ", "!=", "TEXT", null, "STRING"));
        list.add(op("EXISTS", "exists", null, "unary", "STRING"));
        list.add(op("DOES_NOT_EXISTS", "does not exist", null, "unary", "STRING"));
        list.add(op("IN", "in", "MULTI_VALUE_INPUT", null, "MULTI_STRING"));
        list.add(op("NOT_IN", "not in", "MULTI_VALUE_INPUT", null, "MULTI_STRING"));
        list.add(op("EQCI", "equalsIgnoreCase", null, null, "STRING"));
        list.add(op("NEQCI", "!equalsIgnoreCase", null, null, "STRING"));
        return list;
    }

    private static List<Map<String, Object>> numberOperators() {
        List<Map<String, Object>> list = new ArrayList<>();

        list.add(op("EQ", "==", "NUMBER", null, "NUMBER"));
        list.add(op("NEQ", "!=", "NUMBER", null, "NUMBER"));
//        list.add(op("GREATER_THAN", ">", "NUMBER", null, "NUMBER"));
//        list.add(op("LESS_THAN", "<", "NUMBER", null, "NUMBER"));
        list.add(op("EXISTS", "exists", null, "unary", "NUMBER"));
        list.add(op("DOES_NOT_EXISTS", "does_not_exists", null, "unary", "NUMBER"));
//        list.add(op("IN", null, "MULTI_VALUE_INPUT", null, "MULTI_NUMBER"));
        // add NOT_IN only if your API returns it too

        return list;
    }

    private static List<Map<String, Object>> booleanOperators() {
        List<Map<String, Object>> list = new ArrayList<>();

        list.add(op("EQ", "==", "CHECKBOX", null, "BOOLEAN"));
        list.add(op("NEQ", "!=", "CHECKBOX", null, "BOOLEAN"));
        list.add(op("EXISTS", "exists", null, "unary", "BOOLEAN"));
        list.add(op("DOES_NOT_EXISTS", "does_not_exists", null, "unary", "BOOLEAN"));

        return list;
    }

    private static Map<String, Object> op(String key, String displayName,
                                          String uiInputType, String arity, String type) {
        Map<String, Object> m = new HashMap<>();
        m.put("key", key);
        m.put("displayName", displayName);
        m.put("uiInputType", uiInputType);
        m.put("arity", arity);
        m.put("type", type);
        m.put("category", null);
        return m;
    }
}