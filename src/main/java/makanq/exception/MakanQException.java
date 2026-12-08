package makanq.exception;

/**
 * Parent class of all MakanQ business-rule exceptions.
 * Having one parent lets the console and GUI catch every rule violation in
 * one catch block, while services still throw the specific subclass.
 * Checked exception: callers must handle it.
 */
public class MakanQException extends Exception {

    public MakanQException(String message) {
        super(message);
    }
}
