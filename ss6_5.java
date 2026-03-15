import java.util.ArrayList;
import java.util.List;
import java.util.Random;
public class ss6_5 {
    static class BookableTicket {
        private final String ticketId;
        private final String roomName;
        private volatile boolean isSold;
        private volatile boolean isHeld;
        private volatile long holdExpiryTime;
        private volatile boolean isVIP;
        public BookableTicket(String ticketId, String roomName) {
            this.ticketId = ticketId;
            this.roomName = roomName;
            this.isSold = false;
            this.isHeld = false;
            this.holdExpiryTime = 0;
            this.isVIP = false;
        }
        public String getTicketId() { return ticketId; }
        public String getRoomName() { return roomName; }
        public boolean isSold() { return isSold; }
        public void setSold(boolean sold) { this.isSold = sold; }
        public boolean isHeld() { return isHeld; }
        public void setHeld(boolean held) { this.isHeld = held; }
        public long getHoldExpiryTime() { return holdExpiryTime; }
        public void setHoldExpiryTime(long t) { this.holdExpiryTime = t; }
        public boolean isVIP() { return isVIP; }
        public void setVIP(boolean vip) { this.isVIP = vip; }
    }
    static class BookingPool {
        private final String roomName;
        private final List<BookableTicket> tickets;
        public BookingPool(String roomName, int capacity) {
            this.roomName = roomName;
            this.tickets = new ArrayList<>();
            for (int i = 1; i <= capacity; i++) {
                String id = String.format("%s-%03d", roomName, i);
                tickets.add(new BookableTicket(id, roomName));
            }
        }
        public String getRoomName() { return roomName; }
        public synchronized BookableTicket holdTicket(boolean isVIP) {
            for (BookableTicket t : tickets) if (!t.isSold() && !t.isHeld()) {
                t.setHeld(true);
                t.setHoldExpiryTime(System.currentTimeMillis() + 5000);
                t.setVIP(isVIP);
                return t;
            }
            return null;
        }
        public synchronized boolean sellHeldTicket(BookableTicket ticket) {
            if (ticket == null || !ticket.getRoomName().equals(roomName)) return false;
            if (!ticket.isHeld() || ticket.isSold()) return false;
            ticket.setSold(true);
            ticket.setHeld(false);
            return true;
        }
        public synchronized void releaseExpiredTickets() {
            long now = System.currentTimeMillis();
            for (BookableTicket t : tickets) if (t.isHeld() && now >= t.getHoldExpiryTime()) {
                t.setHeld(false);
                System.out.println("Vé " + t.getTicketId() + " hết hạn giữ, đã trả lại kho");
            }
        }
    }
    static class Counter implements Runnable {
        private final String counterName;
        private final BookingPool[] pools;
        private final Random random = new Random();
        private volatile boolean running = true;
        public Counter(String counterName, BookingPool... pools) {
            this.counterName = counterName;
            this.pools = pools;
        }
        public void stop() { running = false; }
        @Override
        public void run() {
            while (running) {
                BookingPool pool = pools[random.nextInt(pools.length)];
                boolean isVIP = random.nextBoolean();
                BookableTicket ticket = pool.holdTicket(isVIP);
                if (ticket == null) {
                    System.out.println(counterName + ": Vé phòng " + pool.getRoomName() + " đang được giữ bởi quầy khác, chờ...");
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                    continue;
                }
                String vipStr = ticket.isVIP() ? " (VIP)" : "";
                System.out.println(counterName + ": Đã giữ vé " + ticket.getTicketId() + vipStr + ". Vui lòng thanh toán trong 5s");
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    pool.releaseExpiredTickets();
                    return;
                }
                if (pool.sellHeldTicket(ticket)) System.out.println(counterName + ": Thanh toán thành công vé " + ticket.getTicketId());
                try {
                    Thread.sleep(200);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }
    static class TimeoutManager implements Runnable {
        private final BookingPool[] pools;
        private volatile boolean running = true;
        public TimeoutManager(BookingPool... pools) {
            this.pools = pools;
        }
        public void stop() {
            running = false; 
        }

        @Override
        public void run() {
            while (running) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                if (!running) return;
                for (BookingPool p : pools) p.releaseExpiredTickets();
            }
        }
    }
    public static void main(String[] args) throws InterruptedException {
        BookingPool roomA = new BookingPool("A", 4);
        BookingPool roomB = new BookingPool("B", 5);
        BookingPool roomC = new BookingPool("C", 3);
        BookingPool[] pools = { roomA, roomB, roomC };
        Counter c1 = new Counter("Quầy 1", pools);
        Counter c2 = new Counter("Quầy 2", pools);
        Counter c3 = new Counter("Quầy 3", pools);
        Counter c4 = new Counter("Quầy 4", pools);
        Counter c5 = new Counter("Quầy 5", pools);
        TimeoutManager timeoutManager = new TimeoutManager(pools);
        Thread t1 = new Thread(c1);
        Thread t2 = new Thread(c2);
        Thread t3 = new Thread(c3);
        Thread t4 = new Thread(c4);
        Thread t5 = new Thread(c5);
        Thread tTimeout = new Thread(timeoutManager);
        tTimeout.setDaemon(true);
        t1.start();
        t2.start();
        t3.start();
        t4.start();
        t5.start();
        tTimeout.start();
        Thread.sleep(25_000);
        c1.stop();
        c2.stop();
        c3.stop();
        c4.stop();
        c5.stop();
        timeoutManager.stop();
        t1.join(2000);
        t2.join(2000);
        t3.join(2000);
        t4.join(2000);
        t5.join(2000);
        System.out.println("\nKết thúc chương trình");
    }
}
