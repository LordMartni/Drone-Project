import javax.swing.JFrame;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;



public class swingKeylistener {
    void main() {

        //Initialize the JFrame class which can take keystrokes
        JFrame frame = new JFrame();

        //Shows a window which allows the program to actually run
        //Probably because the JFrame class is used to make windows applications
        frame.setVisible(true);

        //Adds the actual key listener, not sure why it has to be encapsulated within itself
        frame.addKeyListener(new KeyAdapter(){

            //Adds the specific keys that the program is listening for, should be self-explanatory
            public void keyPressed(KeyEvent e){
                int key = e.getKeyCode();
                if(key == KeyEvent.VK_LEFT){
                    IO.println("Left key was pressed");
                }
                if(key == KeyEvent.VK_RIGHT){
                    IO.println("Right key was pressed");
                }
                if(key == KeyEvent.VK_UP){
                    IO.println("Up key was pressed");
                }
                if(key == KeyEvent.VK_DOWN){
                    IO.println("Down key was pressed");
                }
                //Shuts down the program, if you just press the 'x' in the corner of the swing window it doesn't close the program
                if(key == KeyEvent.VK_ENTER){
                    IO.println("Enter key was pressed, exiting program");
                    System.exit(0);
                }
            }
        });
    }
}