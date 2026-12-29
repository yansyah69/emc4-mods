package com.android.settings.emc4;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Settings-side IPC for /data/system/emc4_mods. Settings runs as
 * android.uid.system / system_app and writes config.json for emc4modsd.
 */
public final class Emc4ConfigStore {
    public static final String DIR = "/data/system/emc4_mods";
    public static final String CONFIG = DIR + "/config.json";
    public static final String STATUS = DIR + "/status.json";
    public static final String QUEUE = DIR + "/cmd.queue";
    public static final String KEYBOX = DIR + "/keybox.xml";

    private Emc4ConfigStore() {}

    public static synchronized JSONObject load() {
        try {
            File file = new File(CONFIG);
            if (!file.isFile()) {
                return defaults();
            }
            String raw = readFile(file);
            if (raw == null || raw.trim().isEmpty()) {
                return defaults();
            }
            return new JSONObject(raw);
        } catch (Exception ignored) {
            return defaults();
        }
    }

    public static synchronized boolean save(JSONObject obj) {
        try {
            File dir = new File(DIR);
            if (!dir.exists() && !dir.mkdirs()) {
                return false;
            }
            File tmp = new File(DIR + "/config.json.tmp");
            File target = new File(CONFIG);
            writeFile(tmp, obj.toString(2) + "\n");
            if (!tmp.renameTo(target)) {
                writeFile(target, obj.toString(2) + "\n");
                tmp.delete();
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static boolean getBool(String key, boolean def) {
        return load().optBoolean(key, def);
    }

    public static int getInt(String key, int def) {
        return load().optInt(key, def);
    }

    public static String getString(String key, String def) {
        return load().optString(key, def);
    }

    public static void putBool(String key, boolean value) {
        JSONObject obj = load();
        try {
            obj.put(key, value);
            save(obj);
        } catch (Exception ignored) {
        }
    }

    public static void putInt(String key, int value) {
        JSONObject obj = load();
        try {
            obj.put(key, value);
            save(obj);
        } catch (Exception ignored) {
        }
    }

    public static void putString(String key, String value) {
        JSONObject obj = load();
        try {
            obj.put(key, value == null ? "" : value);
            save(obj);
        } catch (Exception ignored) {
        }
    }

    public static String getListCsv(String key) {
        JSONArray arr = load().optJSONArray(key);
        if (arr == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length(); i++) {
            String item = arr.optString(i, "").trim();
            if (item.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(item);
        }
        return sb.toString();
    }

    public static void putListCsv(String key, String csv) {
        JSONObject obj = load();
        JSONArray arr = new JSONArray();
        if (csv != null) {
            for (String part : csv.split("[,\\n]")) {
                String item = part.trim();
                if (!item.isEmpty()) {
                    arr.put(item);
                }
            }
        }
        try {
            obj.put(key, arr);
            save(obj);
        } catch (Exception ignored) {
        }
    }

    public static String statusSummary() {
        try {
            File file = new File(STATUS);
            if (!file.isFile()) {
                return "Daemon belum menulis status.json";
            }
            JSONObject obj = new JSONObject(readFile(file));
            String mode = obj.optString("mode", "unknown");
            int pid = obj.optInt("daemon_pid", 0);
            double temp = obj.optDouble("board_temp_c", obj.optDouble("batt_temp_c", 0));
            boolean keybox = obj.optBoolean("keybox_present", new File(KEYBOX).isFile());
            return "mode=" + mode + " pid=" + pid + " temp=" + temp + "C keybox=" + (keybox ? "yes" : "no");
        } catch (Exception e) {
            return "Status tidak terbaca";
        }
    }

    public static boolean enqueue(String line) {
        try {
            File dir = new File(DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            FileOutputStream out = new FileOutputStream(QUEUE, true);
            out.write((line.replace("\n", "").trim() + "\n").getBytes(StandardCharsets.UTF_8));
            out.close();
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static boolean importKeybox(String xml) {
        if (xml == null) {
            return false;
        }
        String clean = xml.trim();
        if (clean.isEmpty()) {
            return false;
        }
        if (!(clean.contains("AndroidAttestation") || clean.contains("Keybox") || clean.contains("PrivateKey"))) {
            return false;
        }
        try {
            writeFile(new File(KEYBOX), clean);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static JSONObject defaults() {
        JSONObject obj = new JSONObject();
        try {
            obj.put("charging_control_enabled", false);
            obj.put("charging_watt_limit", 90);
            obj.put("bypass_charging_enabled", false);
            obj.put("bypass_target_games", new JSONArray());
            obj.put("thermal_profile", "stock");
            obj.put("per_app_thermal", new JSONObject());
            obj.put("unlock_120fps", false);
            obj.put("disable_thermal_dimming", false);
            obj.put("fps_overlay_mode", "off");
            obj.put("monet_color", "auto");
            obj.put("monet_style", "tonal");
            obj.put("hidden_storage_paths", new JSONArray());
            obj.put("hidden_storage_target_apps", new JSONArray());
            obj.put("hma_target_apps", new JSONArray());
            obj.put("corepatch_enabled", true);
            obj.put("disable_flag_secure", false);
            obj.put("disable_flag_secure_apps", new JSONArray());
            obj.put("hide_privacy_dot", false);
            obj.put("device_spoof_enabled", false);
            obj.put("device_spoof_brand", "");
            obj.put("device_spoof_manufacturer", "");
            obj.put("device_spoof_model", "");
            obj.put("device_spoof_device", "");
            obj.put("device_spoof_fingerprint", "");
            obj.put("device_spoof_target_apps", new JSONArray());
            obj.put("strong_integrity_enabled", false);
            obj.put("fuse_hide_enabled", false);
            obj.put("hma_enabled", false);
            obj.put("hyperisland_glow", false);
            obj.put("hyperisland_media", false);
            obj.put("hyperisland_charging", false);
            obj.put("media_progress_style", false);
        } catch (Exception ignored) {
        }
        return obj;
    }

    private static String readFile(File file) throws Exception {
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line).append('\n');
        }
        reader.close();
        return sb.toString();
    }

    private static void writeFile(File file, String text) throws Exception {
        FileOutputStream out = new FileOutputStream(file);
        out.write(text.getBytes(StandardCharsets.UTF_8));
        out.close();
    }

    public static List<String> splitCsv(String csv) {
        List<String> out = new ArrayList<>();
        if (csv == null) {
            return out;
        }
        for (String part : csv.split("[,\\n]")) {
            String item = part.trim();
            if (!item.isEmpty()) {
                out.add(item);
            }
        }
        return out;
    }
}
