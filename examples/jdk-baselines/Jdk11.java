package com.lingxiao.baseline;

import java.net.http.HttpClient;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** 过渡期 JDK 11 白名单。只引用 HTTP 协议类型，不发起请求。 */
public final class Jdk11 {
    public static void main(String[] args) {
        var versions = new ArrayList<HttpClient.Version>(List.of(HttpClient.Version.HTTP_2));
        List<HttpClient.Version> snapshot = List.copyOf(versions);
        versions.clear();
        String label = " HTTP_2 ".strip();
        Set<String> labels = Set.copyOf(Set.of(label));
        Map<String, HttpClient.Version> index = Map.copyOf(Map.of(label, snapshot.get(0)));
        Optional<HttpClient.Version> found = Optional.ofNullable(index.get(labels.toArray(String[]::new)[0]));
        if (label.isBlank() || found.isEmpty() || found.orElseThrow() != HttpClient.Version.HTTP_2) {
            throw new AssertionError("Unexpected protocol version");
        }
    }
}
