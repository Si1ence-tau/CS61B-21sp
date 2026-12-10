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
                repository.commitGitletRepository(args[1], null);
                break;


            case "rm":
                validateNumArgs("rm", args, 2);
                repository.validRepository();
                repository.loadRepository();
                repository.removeStagingFile(args[1]);
                break;

            case "checkout":
                if (args.length > 4 || args.length < 2) {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                }
                repository.validRepository();
                repository.loadRepository();

                if (args.length == 3) {
                    if (!args[1].equals("--")) {
                        System.out.println("Incorrect operands.");
                        System.exit(0);
                    }

                    repository.checkoutHeadFile(args[2]);
                    break;
                }

                if (args.length == 4) {
                    if (!args[2].equals("--")) {
                        System.out.println("Incorrect operands.");
                        System.exit(0);
                    }

                    repository.checkoutCommitFile(args[1], args[3]);
                    break;
                }

                if (args.length == 2) {
                    repository.checkoutBranch(args[1]);
                    break;
                }
                break;

            case "log":
                validateNumArgs("log", args, 1);
                repository.validRepository();
                repository.loadRepository();
                repository.logCommits();
                break;

            case "global-log":
                validateNumArgs("global-log", args, 1);
                repository.validRepository();
                repository.loadRepository();
                repository.globalLogCommit();
                break;

            case "status":
                validateNumArgs("status", args, 1);
                repository.validRepository();
                repository.loadRepository();
                repository.printStatus();
                break;

            case "branch":
                validateNumArgs("branch", args, 2);
                repository.validRepository();
                repository.loadRepository();
                repository.createNewBranch(args[1]);
                break;

            case "rm-branch":
                validateNumArgs("rm-branch", args, 2);
                repository.validRepository();
                repository.loadRepository();
                repository.removeBranch(args[1]);
                break;

            case "find":
                validateNumArgs("find", args, 2);
                repository.validRepository();
                repository.loadRepository();
                repository.findCommit(args[1]);
                break;

            case "reset":
                validateNumArgs("reset", args, 2);
                repository.validRepository();
                repository.loadRepository();
                repository.resetByCommitId(args[1]);
                break;

            case "merge":
                validateNumArgs("merge", args, 2);
                repository.validRepository();
                repository.loadRepository();
                repository.mergeBranch(args[1]);
                break;

            case "add-remote":
                validateNumArgs("add-remote", args, 3);
                repository.loadRepository();
                repository.remoteAdd(args[1], args[2]);
                break;

            case "rm-remote":
                validateNumArgs("rm-remote", args, 2);
                repository.loadRepository();
                repository.remoteRemove(args[1]);
                break;

            case "push":
                validateNumArgs("push", args, 3);
                repository.loadRepository();
                repository.validRemoteRepo(args[1]);
                repository.loadRemoteRepo(args[1]);
                repository.remotePush(args[1], args[2]);
                break;


            case "pull":
                validateNumArgs("pull", args, 3);
                repository.loadRepository();
                repository.validRemoteRepo(args[1]);
                repository.loadRemoteRepo(args[1]);
                repository.remotePull(args[1], args[2]);
                break;

            case "fetch":
                validateNumArgs("fetch", args, 3);
                repository.loadRepository();
                repository.validRemoteRepo(args[1]);
                repository.loadRemoteRepo(args[1]);
                repository.remoteFetch(args[1], args[2]);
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
