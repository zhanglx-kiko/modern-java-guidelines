package com.lingxiao.guidelines.violations;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * 演示集合、并发、资源释放、异常处理、协议格式、日志和控制流中的常见错误。
 *
 * <p>在 IntelliJ IDEA 中打开 {@code examples} 项目，{@code Lingxiao Examples JDK21} 检查方案会按注释报告错误和警告。
 * {@code SCOPE_WARNING} 表示示例已为本文件启用该检查。使用通用 JDK 8、21 或 25 方案时，请按业务范围启用。
 * {@code QUICK_FIX} 和 {@code NO_QUICK_FIX} 表示当前表达式是否适用所述自动修复。
 */
public class ConcurrencyAndResourceViolations {

    // EXPECT_ERROR: [NUL-03] 预期错误。badOptionalField 使用 Optional 作为字段类型，应按业务空值约定存储字符串。
    private Optional<String> badOptionalField = Optional.empty();

    public Map<String, Integer> demonstrateCollectionAndConcurrencyViolations(
            List<String> orderNos,
            // EXPECT_ERROR: [NUL-03] 预期错误。maybeOrderNo 使用 Optional 作为形参。调用方应先处理缺失情况，再传入订单号。
            Optional<String> maybeOrderNo) throws InterruptedException {
        // EXPECT_ERROR: [COL-02] [CTL-01] 预期有两项错误。将 size() == 0 改为 isEmpty()，并用大括号包住 if 的返回语句。
        if (orderNos.size() == 0)
            return Map.of();

        // EXPECT_ERROR + QUICK_FIX: [COL-05] 预期错误。自动修复结果为 HashMap.<String, Integer>newHashMap(orderNos.size())。
        Map<String, Integer> lengthByOrderNo = new HashMap<String, Integer>((int) (orderNos.size() / 0.75F + 1.0F));

        // SCOPE_WARNING: [COL-09] 预期警告。在线请求中使用 parallelStream() 会占用共享线程池，此处应使用 stream()。
        long count = orderNos.parallelStream().filter(s -> !s.isBlank()).count();

        // EXPECT_ERROR: [CON-01] 预期错误。newFixedThreadPool 使用无界队列，应显式配置有界队列和拒绝策略。
        // EXPECT_WARNING: [RES-01] 预期警告。在 JDK 21 中，用 try-with-resources 管理本方法创建的 ExecutorService。
        ExecutorService badPool = Executors.newFixedThreadPool(4);
        Future<Integer> pending = badPool.submit(orderNos::size);
        badPool.shutdown();

        // EXPECT_ERROR: [NUL-03] 预期错误。maybeOrderNo.get() 在订单号缺失时会抛出异常，应显式处理缺失情况。
        String first = maybeOrderNo.get();

        // SCOPE_WARNING: [AGT-08] 预期警告。Thread.sleep(50L) 无法保证任务完成，应使用 Future.get 并指定等待超时。
        Thread.sleep(50L);
        boolean finished = pending.isDone();

        // SCOPE_WARNING: [SEC-04] 预期警告。new Random() 不适合生成安全验证码，应使用 SecureRandom。
        int verificationCode = new Random().nextInt(100_000, 1_000_000);

        // SCOPE_WARNING: [RES-04] 预期警告。formatted() 使用默认区域设置。此处的区域中立协议数字应使用 String.format(Locale.ROOT, ...)。
        String protocol = "%.2f-%d-%d".formatted(1.5D, count, verificationCode);

        // EXPECT_ERROR: [LOG-01] 预期错误。将 System.out.println(...) 改为参数化日志调用。
        System.out.println("length=" + protocol.length() + ", " + finished + ", " + badOptionalField.isPresent());

        lengthByOrderNo.put(first, first.length());
        return lengthByOrderNo;
    }

    public Map<String, Integer> createMapWithFixedCapacity() {
        // EXPECT_OK + NO_QUICK_FIX: [COL-05] 无此项诊断。new HashMap<>(16) 显式指定初始容量，此项检查保留该构造器。
        return new HashMap<>(16);
    }

    public Map<String, Integer> createMapForOrders(List<String> orderNos) {
        // EXPECT_ERROR + NO_QUICK_FIX: [COL-05] 预期错误。请手动改为 HashMap.newHashMap(orderNos.size())。
        return new HashMap<>(orderNos.size());
    }

    public Map<String, Integer> createDiamondFormulaMapForOrders(List<String> orderNos) {
        // EXPECT_ERROR + QUICK_FIX: [COL-05] 预期错误。自动修复结果为 HashMap.newHashMap(orderNos.size())。
        return new HashMap<>((int) (orderNos.size() / 0.75F + 1.0F));
    }

    public int demonstrateExceptionAndResourceViolations(byte[] payload) {
        // EXPECT_ERROR: [RES-02] 预期错误。将 Charset.forName("UTF-8") 改为 StandardCharsets.UTF_8。
        String text = new String(payload, java.nio.charset.Charset.forName("UTF-8"));

        Object obj = text;
        if (obj instanceof String) {
            // EXPECT_ERROR: [DOP-05] 预期错误。将 instanceof String 改为 instanceof String cast，即可移除 (String) obj。
            String cast = (String) obj;
            // EXPECT_ERROR: [LOG-01] 预期错误。将 System.err.println(...) 改为日志调用，并确认输出内容可公开记录。
            System.err.println(cast);
        }

        InputStream stream = null;
        // EXPECT_ERROR: [RES-01] 预期错误。将 FileInputStream 的创建移入 try-with-resources，退出时自动关闭。
        try {
            stream = new FileInputStream("demo.txt");
            int firstByte = stream.read();
            if (firstByte < 0) {
                // EXPECT_ERROR: [EXC-02] 预期错误。new IllegalStateException(...) 仅创建异常，应加上 throw。
                new IllegalStateException("Empty stream");
            }
            return firstByte;
        } catch (IOException ex) {
            // EXPECT_ERROR: [LOG-01] 预期错误。移除 ex.printStackTrace()，将原异常交给上层统一记录。
            ex.printStackTrace();
            throw new IllegalStateException("读取示例文件失败", ex);
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (IOException ex2) { } // EXPECT_ERROR: [EXC-01] 预期错误。空 catch 丢弃关闭异常，应由 try-with-resources 处理。
            }
            // EXPECT_ERROR: [EXC-03] 预期错误。移除 finally 中的 return 0，保留 try 的返回值或抛出的异常。
            return 0;
        }
    }

    public void catchThrowableInBusinessCode(Runnable action) {
        try {
            action.run();
        } catch (Throwable failure) { // PMD: [EXC-01] AvoidCatchingThrowable
            throw new IllegalStateException("Business action failed", failure);
        }
    }

    // EXPECT_ERROR: [AGT-09] 预期有两项错误，均标在方法名上。六个形参可按职责分组，四层嵌套可通过提前返回简化。
    public int tooManyParametersViolation(
            int p1, int p2, int p3, int p4, int p5, int p6) {
        // EXPECT_ERROR: [AGT-09] 预期错误。将嵌套的条件表达式拆为独立分支，使各个返回值的条件清晰可见。
        int score = p1 > 0 ? (p2 > 0 ? p3 : p4) : p5;

        if (p1 > 0) {
            if (p2 > 0) {
                if (p3 > 0) {
                    if (p4 > 0) { // [AGT-09] 此处达到第四层嵌套，IDEA 在方法声明处报告。
                        return score + p6;
                    }
                }
            }
        }
        return score;
    }
}
