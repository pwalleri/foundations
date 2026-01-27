package com.foundations.guard;

import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ScanResult;
import jakarta.ws.rs.HttpMethod;
import jakarta.ws.rs.Path;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guardrail: fail fast if we accidentally create duplicate JAX-RS routes.
 *
 * This is exactly what caused the /health ambiguity and the 404s.
 */
public class NoDuplicateJaxRsRoutesTest {

    @Test
    void noDuplicateRoutes() throws Exception {
        Map<String, String> firstSeenAt = new HashMap<>();
        Set<String> duplicates = new HashSet<>();

        // ClassGraph renamed whitelist/blacklist -> accept/reject in newer releases.
        // Use reflection so this test compiles & runs regardless of the ClassGraph version
        // resolved in the build (NetBeans caches can be surprising).
        ClassGraph cg = new ClassGraph()
                .enableClassInfo()
                .enableAnnotationInfo();
        cg = acceptOrWhitelistPackages(cg, "com.foundations");

        try (ScanResult scan = cg.scan()) {

            for (ClassInfo ci : scan.getClassesWithAnnotation(Path.class.getName())) {
                Class<?> clazz = ci.loadClass();
                Path classPath = clazz.getAnnotation(Path.class);
                String classPathVal = classPath == null ? "" : normalize(classPath.value());

                for (Method m : clazz.getDeclaredMethods()) {
                    String http = httpMethod(m);
                    if (http == null) continue;

                    Path methodPath = m.getAnnotation(Path.class);
                    String methodPathVal = methodPath == null ? "" : normalize(methodPath.value());

                    String fullPath = joinPaths(classPathVal, methodPathVal);
                    String key = http + " " + fullPath;

                    String where = clazz.getName() + "#" + m.getName() + "()";
                    String prior = firstSeenAt.putIfAbsent(key, where);
                    if (prior != null) {
                        duplicates.add(key + "\n  - " + prior + "\n  - " + where);
                    }
                }
            }
        }

        assertTrue(duplicates.isEmpty(),
                "Duplicate JAX-RS routes detected (these will crash Jersey):\n\n" + String.join("\n\n", duplicates));
    }

    private static ClassGraph acceptOrWhitelistPackages(ClassGraph cg, String pkg) {
        try {
            // Newer ClassGraph: acceptPackages(String...)
            return (ClassGraph) ClassGraph.class
                    .getMethod("acceptPackages", String[].class)
                    .invoke(cg, (Object) new String[]{pkg});
        } catch (NoSuchMethodException ignored) {
            try {
                // Older ClassGraph: whitelistPackages(String...)
                return (ClassGraph) ClassGraph.class
                        .getMethod("whitelistPackages", String[].class)
                        .invoke(cg, (Object) new String[]{pkg});
            } catch (Exception e) {
                throw new IllegalStateException("Unable to configure ClassGraph package filter", e);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Unable to configure ClassGraph package filter", e);
        }
    }

    private static String httpMethod(Method m) {
        for (Annotation a : m.getAnnotations()) {
            HttpMethod hm = a.annotationType().getAnnotation(HttpMethod.class);
            if (hm != null) return hm.value();
        }
        return null;
    }

    private static String normalize(String p) {
        if (p == null) return "";
        String s = p.trim();
        if (s.isEmpty()) return "";
        if (!s.startsWith("/")) s = "/" + s;
        // strip trailing slash (except root)
        if (s.length() > 1 && s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    private static String joinPaths(String a, String b) {
        String left = normalize(a);
        String right = normalize(b);
        if (left.equals("/")) left = "";
        if (right.equals("/")) right = "";
        String joined = (left + right).replaceAll("//+", "/");
        return joined.isEmpty() ? "/" : joined;
    }
}
