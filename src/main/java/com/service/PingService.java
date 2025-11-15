package com.service;

import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

public final class PingService {
    private PingService() {}
    public static CompletableFuture<String> ping(String url) {
        return Network.getAsync(url).thenApply(HttpResponse::body);
    }
}