public class ss6_1 {
    public static void main(String[] args) throws InterruptedException {
        TicketPool roomA = new TicketPool("A", 10);
        TicketPool roomB = new TicketPool("B", 10);
        roomA.setNoMoreSupply();
        roomB.setNoMoreSupply();
        BookingCounter counter1 = new BookingCounter("Quầy 1", roomA, roomB);
        BookingCounter counter2 = new BookingCounter("Quầy 2", roomA, roomB);
        Thread t1 = new Thread(counter1);
        Thread t2 = new Thread(counter2);
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        System.out.println("\nKết thúc chương trình");
        System.out.println(counter1.getCounterName() + " bán được: " + counter1.getSoldCount() + " vé");
        System.out.println(counter2.getCounterName() + " bán được: " + counter2.getSoldCount() + " vé");
        System.out.println("Vé còn lại phòng A: " + roomA.getRemainingCount());
        System.out.println("Vé còn lại phòng B: " + roomB.getRemainingCount());
    }
}
