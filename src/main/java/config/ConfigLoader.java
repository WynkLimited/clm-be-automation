package config;

import com.typesafe.config.Config;
import com.typesafe.config.ConfigFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ConfigLoader {
    public final static Config config = ConfigFactory.load("env");
    public final static String environment = System.getProperty("env") == null ? "preprod" : System.getProperty("env");


    private static final Logger log = LoggerFactory.getLogger(ConfigLoader.class);

    public static String getEnv() {
        return environment;
    }

    public static Config load() {
        if (config.hasPath(environment)) {
            log.info("Running the tests against:" + environment);
            return config.getConfig(environment).withFallback(config);
        }
        return config;
    }
    // Add this method
    public static String get(String key) {

        return load().getString(key);
    }
}
//package config;
//
//import com.typesafe.config.Config;
//import com.typesafe.config.ConfigFactory;
//
//public class ConfigLoader {
//
//    private static final String env = System.getProperty("env", "preprod");
//    private static final Config config = ConfigFactory.load("env").getConfig(env);
//
//    public static String getEnv() {
//        return env;
//    }
//
//    public static String get(String key) {
//        return config.getString(key);
//    }
//
//    public static Config load() {
//        return config;
//    }
//}