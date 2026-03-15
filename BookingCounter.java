import java.util.Random;
public class BookingCounter implements Runnable {
    private String counterName;
    private TicketPool roomA;
    private TicketPool roomB;
    private int soldCount;
    private long saleDelayMs;
    private Boolean lockOrderAFirst;
    private boolean comboOnly;
    private Random random = new Random();
    public BookingCounter(String counterName, TicketPool roomA, TicketPool roomB) {
        this(counterName, roomA, roomB, 0);
    }
    public BookingCounter(String counterName, TicketPool roomA, TicketPool roomB, long saleDelayMs) {
        this(counterName, roomA, roomB, saleDelayMs, null, false);
    }
    public BookingCounter(String counterName, TicketPool roomA, TicketPool roomB, long saleDelayMs, Boolean lockOrderAFirst, boolean comboOnly) {
        this.counterName = counterName;
        this.roomA = roomA;
        this.roomB = roomB;
        this.soldCount = 0;
        this.saleDelayMs = saleDelayMs;
        this.lockOrderAFirst = lockOrderAFirst;
        this.comboOnly = comboOnly;
    }
    public int getSoldCount() {
        return soldCount;
    }
    public String getCounterName() {
        return counterName;
    }
    public boolean sellCombo() {
        TicketPool first, second;
        if (lockOrderAFirst == null) {
            if (roomA.getRoomName().compareTo(roomB.getRoomName()) <= 0) {
                first = roomA;
                second = roomB;
            } else {
                first = roomB;
                second = roomA;
            }
        } else if (lockOrderAFirst) {
            first = roomA;
            second = roomB;
        } else {
            first = roomB;
            second = roomA;
        }
        synchronized (first) {
            Ticket t1 = first.sellTicket();
            if (t1 != null) System.out.println(counterName + ": Đã lấy vé " + t1.getTicketId());
            System.out.println(counterName + ": Đang chờ vé " + second.getRoomName() + "...");
            synchronized (second) {
                Ticket t2 = second.sellTicket();
                if (t2 != null) System.out.println(counterName + ": Đã lấy vé " + t2.getTicketId());
                if (t1 != null && t2 != null) {
                    soldCount += 2;
                    System.out.println(counterName + " bán combo thành công: " + t1.getTicketId() + " & " + t2.getTicketId());
                    return true;
                } else {
                    if (t1 != null) first.returnTicket(t1);
                    if (t2 != null) second.returnTicket(t2);
                    String roomOut = (t1 == null) ? first.getRoomName() : second.getRoomName();
                    System.out.println(counterName + ": Hết vé phòng " + roomOut + ", bán combo thất bại");
                    return false;
                }
            }
        }
    }

    @Override
    public void run() {
        if (comboOnly) {
            while (sellCombo()) {
                if (saleDelayMs > 0) {
                    try {
                        Thread.sleep(saleDelayMs);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
            return;
        }
        while (true) {
            TicketPool pool = random.nextBoolean() ? roomA : roomB;
            Ticket ticket = pool.sellTicket(counterName);
            if (ticket != null) {
                soldCount++;
                System.out.println(counterName + " bán vé phòng " + pool.getRoomName());
                System.out.println(counterName + " đã bán vé " + ticket.getTicketId());
                if (saleDelayMs > 0) {
                    try {
                        Thread.sleep(saleDelayMs);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
            if (roomA.getRemainingCount() == 0 && roomB.getRemainingCount() == 0) break;
        }
    }
}
