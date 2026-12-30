package net.claustra01.tfcm.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

final class ContentConditions {
    static JsonObject optional(String id) {
        JsonObject entry = new JsonObject();
        entry.addProperty("id", id);
        entry.addProperty("required", false);
        return entry;
    }

    static JsonObject ore(String id) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "tfcm:ore_enabled");
        condition.addProperty("ore", id);
        return condition;
    }

    static JsonObject metal(String id) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "tfcm:metal_enabled");
        condition.addProperty("metal", id);
        return condition;
    }

    static JsonObject modLoaded(String id) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "neoforge:mod_loaded");
        condition.addProperty("modid", id);
        return condition;
    }

    static JsonObject requiresAe2(JsonObject json) {
        JsonArray conditions = new JsonArray();
        conditions.add(modLoaded("ae2"));
        json.add("neoforge:conditions", conditions);
        return json;
    }

    private ContentConditions() {
    }
}
