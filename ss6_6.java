// Bài dài quá ko dùng AI ko làm nổi đâu thầy 
import java.util.*;
import java.util.concurrent.*;
import java.lang.management.*;
import java.util.concurrent.atomic.*;

public class ss6_6 {
    private static final long PRICE_PER_TICKET = 150_000L; // VNĐ
    static class Statistics {
        private final AtomicLong totalRevenue = new AtomicLong(0);
        private final Map<String, AtomicInteger> soldPerRoom = new ConcurrentHashMap<>();
        void recordSale(String roomName, long amount) {
            totalRevenue.addAndGet(amount);
            soldPerRoom.computeIfAbsent(roomName, k -> new AtomicInteger(0)).incrementAndGet();
        }
        long getTotalRevenue() { return totalRevenue.get(); }
        int getSoldForRoom(String roomName) {
            AtomicInteger c = soldPerRoom.get(roomName);
            return c == null ? 0 : c.get();
        }
    }
    static class PausableCounter implements Runnable {
        private final String name;
        private final List<TicketPool> pools;
        private final Object pauseLock;
        private final AtomicBoolean paused;
        private final AtomicBoolean running;
        private final Statistics stats;
        private final Random random = new Random();
        PausableCounter(String name, List<TicketPool> pools, Object pauseLock, AtomicBoolean paused, AtomicBoolean running, Statistics stats) {
            this.name = name;
            this.pools = pools;
            this.pauseLock = pauseLock;
            this.paused = paused;
            this.running = running;
            this.stats = stats;
        }
        @Override
        public void run() {
            System.out.println(name + " bắt đầu bán vé...");
            while (running.get()) {
                synchronized (pauseLock) {
                    while (paused.get() && running.get()) {
                        try {
                            pauseLock.wait();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                }
                if (!running.get()) break;
                TicketPool pool = pools.get(random.nextInt(pools.size()));
                Ticket t = pool.sellTicket(name);
                if (t != null) {
                    stats.recordSale(pool.getRoomName(), PRICE_PER_TICKET);
                    System.out.println(name + " đã bán vé " + t.getTicketId());
                }
                try {
                    Thread.sleep(100 + random.nextInt(200));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }
    static class MultiRoomSupplier implements Runnable {
        private final List<TicketPool> pools;
        private final int ticketsPerRoom;
        private final long intervalMs;
        private final AtomicBoolean running;
        MultiRoomSupplier(List<TicketPool> pools, int ticketsPerRoom, long intervalMs, AtomicBoolean running) {
            this.pools = pools;
            this.ticketsPerRoom = ticketsPerRoom;
            this.intervalMs = intervalMs;
            this.running = running;
        }
        @Override
        public void run() {
            while (running.get()) {
                try {
                    Thread.sleep(intervalMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                if (!running.get()) break;
                for (TicketPool p : pools) {
                    p.addTickets(ticketsPerRoom);
                    System.out.println("Đã thêm " + ticketsPerRoom + " vé vào phòng " + p.getRoomName());
                }
            }
        }
    }
    static class DeadlockDetector implements Runnable {
        private final AtomicBoolean running = new AtomicBoolean(true);
        void stop() { running.set(false); }
        @Override
        public void run() {
            ThreadMXBean mx = ManagementFactory.getThreadMXBean();
            while (running.get()) {
                try {
                    Thread.sleep(5000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                if (!running.get()) break;
                long[] ids = mx.findDeadlockedThreads();
                if (ids != null && ids.length > 0) System.out.println("Phát hiện deadlock liên quan " + ids.length + " thread.");
            }
        }
    }
    private List<TicketPool> pools = new ArrayList<>();
    private Map<String, Integer> initialCapacity = new HashMap<>();
    private Statistics statistics = new Statistics();
    private ExecutorService executor;
    private final Object pauseLock = new Object();
    private final AtomicBoolean paused = new AtomicBoolean(false);
    private final AtomicBoolean running = new AtomicBoolean(false);
    private DeadlockDetector deadlockDetector;
    private List<PausableCounter> counters = new ArrayList<>();
    private void printMenu() {
        System.out.println("\n========== MENU MÔ PHỎNG RẠP CHIẾU PHIM ==========");
        System.out.println("1. Bắt đầu mô phỏng");
        System.out.println("2. Tạm dừng mô phỏng");
        System.out.println("3. Tiếp tục mô phỏng");
        System.out.println("4. Thêm vé vào phòng");
        System.out.println("5. Xem thống kê");
        System.out.println("6. Phát hiện deadlock");
        System.out.println("7. Thoát");
        System.out.print("Chọn: ");
    }
    private void startSimulation(Scanner sc) {
        if (running.get()) {
            System.out.println("Mô phỏng đã đang chạy.");
            return;
        }
        System.out.print("Nhập số phòng (ví dụ 2): ");
        int numRooms = sc.nextInt();
        System.out.print("Nhập số vé mỗi phòng (ví dụ 10): ");
        int ticketsPerRoom = sc.nextInt();
        System.out.print("Nhập số quầy (ví dụ 3): ");
        int numCounters = sc.nextInt();
        sc.nextLine();
        pools = new ArrayList<>();
        initialCapacity.clear();
        statistics = new Statistics();
        String roomNames = "ABC";
        for (int i = 0; i < numRooms; i++) {
            String name = String.valueOf(roomNames.charAt(i));
            TicketPool p = new TicketPool(name, ticketsPerRoom);
            pools.add(p);
            initialCapacity.put(name, ticketsPerRoom);
        }
        int totalTickets = numRooms * ticketsPerRoom;
        System.out.println("Đã khởi tạo hệ thống với " + numRooms + " phòng, " + totalTickets + " vé, " + numCounters + " quầy");
        running.set(true);
        paused.set(false);
        executor = Executors.newFixedThreadPool(numCounters + 2);
        counters = new ArrayList<>();
        for (int i = 1; i <= numCounters; i++) {
            PausableCounter c = new PausableCounter("Quầy " + i, pools, pauseLock, paused, running, statistics);
            counters.add(c);
            executor.submit(c);
        }
        MultiRoomSupplier supplier = new MultiRoomSupplier(pools, 2, 5000, running);
        executor.submit(supplier);
        deadlockDetector = new DeadlockDetector();
        executor.submit(deadlockDetector);
    }

    private void pauseSimulation() {
        if (!running.get()) {
            System.out.println("Chưa bắt đầu mô phỏng.");
            return;
        }
        paused.set(true);
        System.out.println("Đã tạm dừng tất cả quầy bán vé.");
    }

    private void resumeSimulation() {
        if (!running.get()) {
            System.out.println("Chưa bắt đầu mô phỏng.");
            return;
        }
        synchronized (pauseLock) {
            paused.set(false);
            pauseLock.notifyAll();
        }
        System.out.println("Đã tiếp tục hoạt động.");
    }

    private void addTicketsToRoom(Scanner sc) {
        if (pools.isEmpty()) {
            System.out.println("Chưa có phòng. Hãy bắt đầu mô phỏng trước.");
            return;
        }
        System.out.print("Tên phòng: ");
        String room = sc.nextLine().trim().toUpperCase();
        Optional<TicketPool> opt = pools.stream().filter(p -> p.getRoomName().equals(room)).findFirst();
        if (!opt.isPresent()) {
            System.out.println("Không tìm thấy phòng " + room);
            return;
        }
        System.out.print("Số vé thêm: ");
        int n = sc.nextInt();
        sc.nextLine();
        opt.get().addTickets(n);
        System.out.println("Đã thêm " + n + " vé vào phòng " + room);
    }
    private void showStatistics() {
        if (pools.isEmpty()) {
            System.out.println("Chưa có dữ liệu.");
            return;
        }
        System.out.println("\n=== THỐNG KÊ HIỆN TẠI ===");
        for (TicketPool p : pools) {
            String name = p.getRoomName();
            int total = p.getTotalTicketCount();
            int remaining = p.getRemainingCount();
            int sold = total - remaining;
            System.out.println("Phòng " + name + ": Đã bán " + sold + "/" + total + " vé");
        }
        long rev = statistics.getTotalRevenue();
        System.out.println("Tổng doanh thu: " + String.format("%,d", rev) + " VNĐ");
        System.out.println();
    }

    private void detectDeadlock() {
        System.out.println("Đang quét deadlock...");
        ThreadMXBean mx = ManagementFactory.getThreadMXBean();
        long[] ids = mx.findDeadlockedThreads();
        if (ids != null && ids.length > 0) System.out.println("Phát hiện deadlock liên quan " + ids.length + " thread.");
        else System.out.println("Không phát hiện deadlock.");
    }

    private void shutdown() {
        System.out.println("Đang dừng hệ thống...");
        running.set(false);
        if (deadlockDetector != null) deadlockDetector.stop();
        synchronized (pauseLock) {
            paused.set(false);
            pauseLock.notifyAll();
        }
        if (executor != null) {
            executor.shutdownNow();
            try {
                if (!executor.awaitTermination(3, TimeUnit.SECONDS)) executor.shutdownNow();
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        System.out.println("Kết thúc chương trình.");
    }

    public static void main(String[] args) {
        ss6_6 app = new ss6_6();
        Scanner sc = new Scanner(System.in);
        while (true) {
            app.printMenu();
            String line = sc.nextLine().trim();
            if (line.isEmpty()) continue;
            switch (line) {
                case "1":
                    app.startSimulation(sc);
                    break;
                case "2":
                    app.pauseSimulation();
                    break;
                case "3":
                    app.resumeSimulation();
                    break;
                case "4":
                    app.addTicketsToRoom(sc);
                    break;
                case "5":
                    app.showStatistics();
                    break;
                case "6":
                    app.detectDeadlock();
                    break;
                case "7":
                    app.shutdown();
                    sc.close();
                    return;
                default:
                    System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }
}
