import dev.pokeshare.ExpiringCache;
import java.util.concurrent.atomic.AtomicLong;
public class CacheTest {
    public static void main(String[] args) {
        var time = new AtomicLong();
        var cache = new ExpiringCache<String,String>(2,10,time::get);
        assert cache.get("unknown")==null;
        cache.put("a","one");
        time.set(2); cache.put("b","two");
        assert "one".equals(cache.get("a"));
        cache.put("c","three");
        assert cache.get("a")==null;
        assert "two".equals(cache.get("b"));
        time.set(11); assert "three".equals(cache.get("c"));
        time.set(12); assert cache.get("b")==null && cache.get("c")==null;
        cache.put("a","old"); time.set(19); cache.put("a","new");
        time.set(25); assert "new".equals(cache.get("a"));
        cache.clear(); assert cache.get("a")==null;
        System.out.println("ExpiringCache: all assertions passed");
    }
}
