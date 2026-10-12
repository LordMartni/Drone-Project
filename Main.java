package dk.ruc.flexlab.TelloDroneJavaInterface;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        TelloDrone drone = new TelloDrone();
        drone.setLogToConsole(true);

        if (!drone.connect()) {
            System.out.println("Could not connect to Tello.");
            return;
        }

        System.out.println("Battery: " + drone.getBatteryPercentage());
        drone.streamOn();

        drone.takeoff();



        System.out.println("Takeoff: " + drone.takeoff());

        System.out.println();
        System.out.println("Press J");

        Scanner scanner = new Scanner(System.in);

        while (scanner.hasNextLine()) {
            String input = scanner.nextLine().trim();

            if (input.equalsIgnoreCase("j")) {
                System.out.println("Landing drone");
                System.out.println("Landing: " + drone.land());
                break;
            } else {
                System.out.println("Unknown key");
            }
        }
        scanner.close();
    }
}