package dk.ruc.flexlab.TelloDroneJavaInterface;

public class Main {

    public static void main(String[] args)  {

        TelloDrone drone = new TelloDrone();

        drone.setLogToConsole(true);

        if (drone.connect()) {
            System.out.println("Battery: " + drone.getBatteryPercentage() + "%");
        } else {
            System.out.println("Could not connect to Tello");
        }

        drone.getBatteryPercentage();

        drone.takeoff();

        //drone.rotateClockwise(360);

        drone.goBackwards(50);
        drone.goForward(50);
        drone.land();
    }
}