public class ss6_3 {
    public static void main(String[] args) throws InterruptedException {
        boolean causeDeadlock = args.length > 0 && args[0].equalsIgnoreCase("deadlock");
        TicketPool roomA = new TicketPool("A", 10);
        TicketPool roomB = new TicketPool("B", 10);
        roomA.setNoMoreSupply();
        roomB.setNoMoreSupply();

        if (causeDeadlock) {
            System.out.println("=== Cài đặt gây DEADLOCK: Quầy 1 khóa A->B, Quầy 2 khóa B->A ===\n");
            BookingCounter counter1 = new BookingCounter("Quầy 1", roomA, roomB, 0, true, true);
            BookingCounter counter2 = new BookingCounter("Quầy 2", roomA, roomB, 0, false, true);
            Thread t1 = new Thread(counter1);
            Thread t2 = new Thread(counter2);
            t1.start();
            t2.start();
            t1.join();
            t2.join();
        } else {
            System.out.println("=== Phòng chống deadlock: Tất cả quầy khóa theo thứ tự mã phòng (A trước B) ===\n");
            BookingCounter counter1 = new BookingCounter("Quầy 1", roomA, roomB, 0, null, true);
            BookingCounter counter2 = new BookingCounter("Quầy 2", roomA, roomB, 0, null, true);
            Thread t1 = new Thread(counter1);
            Thread t2 = new Thread(counter2);
            t1.start();
            t2.start();
            t1.join();
            t2.join();
            System.out.println("\nKết thúc chương trình");
            System.out.println(counter1.getCounterName() + " bán được: " + counter1.getSoldCount() + " vé (combo)");
            System.out.println(counter2.getCounterName() + " bán được: " + counter2.getSoldCount() + " vé (combo)");
            System.out.println("Vé còn lại phòng A: " + roomA.getRemainingCount());
            System.out.println("Vé còn lại phòng B: " + roomB.getRemainingCount());
        }
    }
}
