package gitlet;

/** Driver class for Gitlet, a subset of the Git version-control system.
 *  @author Tau
 */
public class Main {

    /** Usage: java gitlet.Main ARGS, where ARGS contains
     *  <COMMAND> <OPERAND1> <OPERAND2> ... 
     */
    public static void main(String[] args) {

        if (args.length == 0) {
            System.out.println("Please enter a command.");
            return;
        }
        Repository repository = new Repository();
        String firstArg = args[0];
        switch (firstArg) {
            case "init":
                validateNumArgs("init", args, 1);
                repository.initGitletRepository();
                break;
            case "add":
                validateNumArgs("add", args, 2);
                repository.validRepository();
                repository.loadRepository();
                repository.addGitletRepository(args[1]);
                break;
            case "commit":
                validateNumArgs("commit", args, 2);
                repository.validRepository();
                repository.loadRepository();
                repository.commitGitletRepository(args[1]);
                break;
            case "checkout":
                if (args.length > 4 || args.length < 2) {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                }
                repository.validRepository();
                repository.loadRepository();
                if (args.length == 3) {
                    repository.checkoutHead(args[2]);
                    break;
                }
                if (args.length == 4) {
                    repository.checkoutCommit(args[1], args[3]);
                    break;
                }
                break;
            case "log":
                validateNumArgs("log", args, 1);
                repository.validRepository();
                repository.loadRepository();
                repository.logRepository();
                break;
            default:
                System.out.println("No command with that name exists.");
                break;
        }
    }

    /**
     * Checks the number of arguments versus the expected number,
     * throws a RuntimeException if they do not match.
     *
     * @param cmd Name of command you are validating
     * @param args Argument array from command line
     * @param n Number of expected arguments
     */
    private static void validateNumArgs(String cmd, String[] args, int n) {
        if (args.length != n) {
            System.out.println("Incorrect operands.");
            System.exit(0);
        }
    }

}
