package gitlet;

import java.io.File;
import java.io.Serializable;
import java.util.Date;
import java.util.Formatter;
import java.util.Locale;
import java.util.TreeMap;

import static gitlet.Utils.*;


/** Represents a gitlet repository.
 *  store commits and branch information.
 *  does at a high level.
 *
 *  @author Tau
 */
public class Repository implements Serializable {
    /**
     *
     * List all instance variables of the Repository class here with a useful
     * comment above them describing what that variable represents and how that
     * variable is used. We've provided two examples for you.
     */

    /** The current working directory. */
    public static final File CWD = new File(System.getProperty("user.dir"));
    /** The .gitlet directory. */
    public static final File GITLET_DIR = join(CWD, ".gitlet");
    /** The .gitlet/commits directory. */
    public static final File COMMITES_DIR = join(GITLET_DIR, "commits");
    /** The .gitlet/blobs directory. */
    public static final File BLOB_DIR = join(GITLET_DIR, "blobs");
    /** The .gitlet/branches file. */
    public static final File BRANCHES_FILE = join(GITLET_DIR, "branches");
    /** The .gitlet/head file. */
    public static final File HEAD_FILE = join(GITLET_DIR, "head");
    /** The .gitlet/head file. */
    public static final File STAGINGTREE_FILE = join(GITLET_DIR, "stagingTree");
    /**
     * The .gitlet/stagingfiles directory.
     * not used yet.
     */
    public static final File STAGING_DIR = join(GITLET_DIR, "staging");

    private String head;
    private TreeMap<String, String> branches;
    private TreeMap<String, String> stagingTree;

    private void synchroniseRepository() {
        writeObject(HEAD_FILE, head);
        writeObject(BRANCHES_FILE, branches);
        writeObject(STAGINGTREE_FILE, stagingTree);
    }

    public void initGitletRepository() {
        if (GITLET_DIR.exists()) {
            System.out.println("A Gitlet version-control system already exists in the current directory.");
            return;
        }
        GITLET_DIR.mkdir();
        COMMITES_DIR.mkdir();
        BLOB_DIR.mkdir();
        STAGING_DIR.mkdir();
        Commit tmp = new Commit();
        branches = new TreeMap<>();
        branches.put("master", sha1(serialize(tmp)));
        stagingTree = new TreeMap<>();
        head = "master";

        writeCommit(tmp);
        synchroniseRepository();
    }

    private static void writeCommit(Commit commit) {
        File record = join(COMMITES_DIR, sha1(serialize(commit)));
        writeObject(record, commit);
    }

    public void checkStaging() {

    }

    public void validRepository() {
        if (GITLET_DIR.exists()) {
            return;
        }
        System.out.println("Not in an initialized Gitlet directory.");
        System.exit(0);
    }

    public void addGitletRepository(String fileName) {
        File tmp = join(CWD, fileName);
        if (!tmp.exists()) {
            System.out.println("File does not exist.");
            return;
        }
        stagingTree.put(fileName, sha1(readContents(tmp)));
        synchroniseRepository();
    }

    public void commitGitletRepository(String log) {
        Commit tmp = new Commit();
        tmp.setCommitTime(new Date());
        tmp.setMessage(log);
        tmp.setParent(branches.get(head));
        tmp.setSecondParent(null);
        tmp.setTrees(stagingTree);

        for (String name: tmp.getTrees().keySet()) {
            File origin = join(CWD, name);
            File blob = join(BLOB_DIR, tmp.getTrees().get(name));
            if (!blob.exists()) {
                writeContents(blob, readContents(origin));
            }
        }
        writeCommit(tmp);
        branches.put(head, sha1(serialize(tmp)));

        synchroniseRepository();
    }


    public void checkoutHead(String fileName) {
        File commit  = join(COMMITES_DIR, branches.get(head));
        Commit headCommit = readObject(commit, Commit.class);
        String blobHash = headCommit.getTrees().get(fileName);
        if (blobHash == null) {
            System.out.println("File does not exist in that commit.");
            return;
        }
        File replaced = join(CWD, fileName);
        File blob = join(BLOB_DIR, blobHash);
        writeContents(replaced, readContents(blob));
    }

    public void checkoutCommit(String commitId, String fileName) {
        File[] match = COMMITES_DIR.listFiles(
                (dir, name) -> name.startsWith(commitId)
        );
        if (match.length == 0) {
            System.out.println("No commit with that id exists.");
            return;
        }
        if (match.length > 1) {
            System.out.println("More than one commits matches.");
            return;
        }

        Commit chosenCommit = readObject(match[0], Commit.class);
        String blobHash = chosenCommit.getTrees().get(fileName);
        if (blobHash == null) {
            System.out.println("File does not exist in that commit.");
            return;
        }
        File replaced = join(CWD, fileName);
        File blob = join(BLOB_DIR, blobHash);
        writeContents(replaced, readContents(blob));
    }

    public void checkoutBranch() {

    }

    private void printCommitInfo(Commit commit) {

        Date date = commit.getCommitTime();
        System.out.println("===");
        System.out.printf("commit %s\n", sha1(serialize(commit)));
        try (Formatter formatter = new Formatter()) {
            formatter.format(Locale.ENGLISH,
                    "Date: %ta %tb %te %tH:%tM:%tS %tY %tz",
                    date, date, date, date, date, date, date, date);
            System.out.println(formatter);
        }
        System.out.println(commit.getMessage());
        System.out.println();
    }

    public void logRepository() {
        File commitFile = join(COMMITES_DIR, branches.get(head));
        if (!commitFile.exists()) {
            System.out.println("commit File not exist!");
            return;
        }

        Commit commit = readObject(commitFile, Commit.class);
        printCommitInfo(commit);

        while (commit.getParent() != null) {
            commitFile = join(COMMITES_DIR, commit.getParent());
            commit = readObject(commitFile, Commit.class);
            printCommitInfo(commit);
        }

    }

    public void loadRepository() {
        head = readObject(HEAD_FILE, String.class);
        branches = readObject(BRANCHES_FILE, TreeMap.class);
        stagingTree = readObject(STAGINGTREE_FILE, TreeMap.class);
    }

}
