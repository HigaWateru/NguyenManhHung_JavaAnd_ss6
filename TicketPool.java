import java.util.ArrayList;
import java.util.List;
public class TicketPool {
    private String roomName;
    private List<Ticket> tickets;
    private int nextTicketNumber;
    private volatile boolean noMoreSupply;
    public TicketPool(String roomName, int count) {
        this.roomName = roomName;
        this.tickets = new ArrayList<>();
        this.noMoreSupply = false;
        for (int i = 1; i <= count; i++) {
            String id = String.format("%s-%03d", roomName, i);
            tickets.add(new Ticket(id, roomName));
        }
        this.nextTicketNumber = count + 1;
    }
    public synchronized Ticket sellTicket() {
        return sellTicket(null);
    }
    public synchronized Ticket sellTicket(String waiterName) {
        while (true) {
            for (Ticket t : tickets) if (!t.isSold()) {
                t.setSold(true);
                return t;
            }
            if (noMoreSupply) return null;
            if (waiterName != null && !waiterName.isEmpty()) System.out.println(waiterName + ": Hết vé phòng " + roomName + ", đang chờ...");
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
    }
    public synchronized void setNoMoreSupply() {
        this.noMoreSupply = true;
        notifyAll();
    }
    public synchronized void returnTicket(Ticket t) {
        if (t != null && roomName.equals(t.getRoomName())) t.setSold(false);
    }
    public synchronized void addTickets(int count) {
        for (int i = 0; i < count; i++) {
            String id = String.format("%s-%03d", roomName, nextTicketNumber);
            tickets.add(new Ticket(id, roomName));
            nextTicketNumber++;
        }
        notifyAll();
    }

    public synchronized int getRemainingCount() {
        int c = 0;
        for (Ticket t : tickets) if (!t.isSold()) c++;
        return c;
    }
    public int getTotalTicketCount() {
        return tickets.size();
    }
    public String getRoomName() {
        return roomName;
    }
}
