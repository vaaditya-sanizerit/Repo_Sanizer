package com.speechify;

/**
 *
 * Use the provided com.speechify.LRUCacheProviderTest in `src/test/java/LruCacheTest.java` to validate your
 * implementation.
 *
 * You may:
 *  - Read online API references for Java standard library or JVM collections.
 * You must not:
 *  - Read guides about how to code an LRU cache.
 */

public class LRUCacheProvider {
    private static LRUCache<String, User> userCache;

    private LRUCacheProvider() {}

    public static LRUCache<String, User> getUserCache(CacheLimits limits){
        if(userCache == null){
            userCache = new LRUCacheImpl<>(limits.getMaxItemsCount());
        }
        return userCache;
    }
    public static <T> LRUCache<T> createLRUCache(CacheLimits options) {
        throw new UnsupportedOperationException("Implement this function");
    }
}
