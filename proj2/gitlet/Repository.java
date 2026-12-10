package gitlet;


import java.io.File;
import java.io.Serializable;
import java.util.*;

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

    public static final File REMOTEREPO_FILE = join(GITLET_DIR, "remoteRepo");

    private String head;
    private TreeMap<String, String> branches;
    private TreeMap<String, String> stagingTree;

    private TreeMap<String, String> remoteRepo;

    private File remoteCommitsDir;
    private File remoteBlobsDir;

    private File remoteRepoDir;
    private File remoteHeadFile;
    private File remoteBranchesFile;
    private File remoteStagingTreeFile;

    private String remoteHead;
    private TreeMap<String, String> remoteBranches;
    private TreeMap<String, String> remoteStagingTree;

    public void loadRemoteRepo(String repoName) {

        remoteCommitsDir = join(remoteRepoDir, "commits");
        remoteBlobsDir = join(remoteRepoDir, "blobs");

        remoteHeadFile = join(remoteRepoDir, "head");
        remoteBranchesFile = join(remoteRepoDir, "branches");
        remoteStagingTreeFile = join(remoteRepoDir, "stagingTree");

        remoteHead = readObject(remoteHeadFile, String.class);
        remoteBranches = readObject(remoteBranchesFile, TreeMap.class);
        remoteStagingTree = readObject(remoteStagingTreeFile, TreeMap.class);

    }



    private Commit getRemoteCommitById(String id) {
        return readObject(join(remoteCommitsDir, id), Commit.class);
    }

    private Commit getRemoteCommitByName(String name) {
        return readObject(join(remoteCommitsDir, remoteBranches.get(name)), Commit.class);
    }

    private void getRemoteRepoContent(String branchName) {

        Set<String> commits = new TreeSet<>();

        getAllParents(getRemoteCommitByName(branchName), commits);
        commits.add(remoteBranches.get(branchName));

        syncRemoteRepoBlobs(commits);
        syncRemoteRepoCommits(commits);

    }

    private void copyRemoteBlobs(TreeMap<String, String> tree) {

        for (String hash: tree.values()) {
            File localBlob = join(BLOB_DIR, hash);
            File remoteBlob = join(remoteBlobsDir, hash);
            if (!localBlob.exists()) {
                writeObject(localBlob, readContents(remoteBlob));
            }
        }

    }

    private void syncRemoteRepoBlobs(Set<String> commits) {
        for (String id: commits) {
            Commit commit = getRemoteCommitById(id);
            copyRemoteBlobs(commit.getTrees());
        }
    }

    private void syncRemoteRepoCommits(Set<String> commits) {
        for (String id: commits) {
            File localCommit = join(COMMITES_DIR, id);
            File remoteCommit = join(remoteCommitsDir, id);
            if (!localCommit.exists()) {
                writeContents(localCommit, readContents(remoteCommit));
            }
        }
    }

    public Set<String> getPushPath(String fullName) {

        String remoteId = branches.get(fullName);
        Commit localHeadCommit = getCommitByName(head);
        Set<String> path = new TreeSet<>();

        if (!getLocalPath(remoteId, localHeadCommit, path)) {
            System.out.println("Cant find a push path!");
            System.exit(0);
        }
        return path;
    }

    public boolean getLocalPath(String commitId, Commit commit, Set<String> path) {

        if (commit.getParent().equals(commitId)) {
            path.add(sha1(serialize(commit)));
            return true;
        }

        if (commit.getSecondParent().equals(commitId)) {
            path.add(sha1(serialize(commit)));
            return true;
        }

        Commit parent =  getCommitById(commit.getParent());
        Commit secondParent = getCommitById(commit.getSecondParent());

        if (getLocalPath(commitId, parent, path)) {
            path.add(sha1(serialize(commit)));
            return true;
        }

        if (getLocalPath(commitId, secondParent, path)) {
            path.add(sha1(serialize(commit)));
            return true;
        }

        return false;
    }

    private void writeRemoteRepoCommits(Set<String> commits) {
        for (String commitId: commits) {
            File local = join(COMMITES_DIR, commitId);
            File remote = join(remoteCommitsDir, commitId);
            if (!local.exists()) {
                System.out.println("wrong logic! commit not exist!");
            }
            writeContents(remote, readContents(local));
        }
    }

    private void writeRemoteRepoBlobs(TreeMap<String, String> tree) {
        for (String blobId: tree.values()) {
            File local = join(BLOB_DIR, blobId);
            File remote = join(remoteBlobsDir, blobId);
            if (!local.exists()) {
                System.out.println("blob not exist!");
            }
            writeContents(remote, readContents(local));
        }
    }

    private void writeRemoteRepoContent(Set<String> path) {

        writeRemoteRepoCommits(path);
        for (String id: path) {
            Commit commit = getCommitById(id);
            writeRemoteRepoBlobs(commit.getTrees());
        }
    }

    public void remotePush(String repoName, String branchName) {
        String fullLocalName = repoName + "/" + branchName;
        String branchHeadCommitHash = remoteBranches.get(branchName);
        Commit localHeadCommit = getCommitByName(head);
        Set<String> localHeadParents = new TreeSet<>();
        getAllParents(localHeadCommit, localHeadParents);

        if (!localHeadParents.contains(branchHeadCommitHash)) {
            System.out.println("Please pull down remote changes before pushing.");
            System.exit(0);
        }

        Set<String> path = getPushPath(fullLocalName);
        writeRemoteRepoContent(path);
        branches.put(fullLocalName, branches.get(head));

        synchroniseRepository();
        remoteBranches.put(branchName, branches.get(head));
        writeObject(remoteBranchesFile, remoteBranches);

    }

    public void remoteFetch(String repoName, String branchName) {

        if (!remoteBranches.containsKey(branchName)) {
            System.out.println("That remote does not have that branch.");
            System.exit(0);
        }

        String fullName = repoName + "/" + branchName;
        branches.put(fullName, remoteBranches.get(branchName));
        getRemoteRepoContent(branchName);
        synchroniseRepository();

    }


    public void remotePull(String repoName, String branchName) {

        String fullName = repoName + "/" + branchName;
        remoteFetch(repoName, branchName);
        mergeBranch(fullName);
    }

    public void remoteRemove(String repoName) {
        if (remoteRepo.containsKey(repoName)) {

            remoteRepo.remove(repoName);
            synchroniseRepository();

            System.exit(0);
        }

        System.out.println("A remote with that name does not exist.");
    }

    public void remoteAdd(String repoName, String repoDir) {

        if (remoteRepo.containsKey(repoName)) {
            System.out.println("A remote with that name already exists.");
            System.exit(0);
        }

        remoteRepo.put(repoName, repoDir);
        synchroniseRepository();
    }

    private void synchroniseRepository() {
        writeObject(HEAD_FILE, head);
        writeObject(BRANCHES_FILE, branches);
        writeObject(STAGINGTREE_FILE, stagingTree);
        writeObject(REMOTEREPO_FILE, remoteRepo);
    }

    private Commit getCommitById(String commitId) {
        return readObject(join(COMMITES_DIR, commitId), Commit.class);
    }

    private Commit getCommitByName(String branchName) {
        return readObject(join(COMMITES_DIR, branches.get(branchName)), Commit.class);
    }

    public void initGitletRepository() {
        if (GITLET_DIR.exists()) {
            String err = "A Gitlet version-control system already exists in the current directory.";
            System.out.println(err);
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

        remoteRepo = new TreeMap<>();

        writeCommit(tmp);
        synchroniseRepository();
    }

    private static void writeCommit(Commit commit) {
        File record = join(COMMITES_DIR, sha1(serialize(commit)));
        writeObject(record, commit);
    }



    public void findCommit(String message) {
        boolean printed = false;
        List<String> files = plainFilenamesIn(COMMITES_DIR);
        for (String file: files) {
            Commit commit = readObject(join(COMMITES_DIR, file), Commit.class);
            if (commit.getMessage().contains(message)) {
                printed = true;
                System.out.println(file);
            }
        }
        if (!printed) {
            System.out.println("Found no commit with that message.");
        }
    }

    public void validRemoteRepo(String repoName) {

        remoteRepoDir = join(CWD, remoteRepo.get(repoName));

        if (remoteRepoDir.exists()) {
            return;
        }
        System.out.println("Remote directory not found.");
        System.exit(0);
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

    public boolean existFileChanged() {
        TreeMap<String, String> commitTree = getCommitByName(head).getTrees();

        for (String file: stagingTree.keySet()) {
            if (!commitTree.containsKey(file)) {
                return true;
            }
            if (!commitTree.get(file).equals(stagingTree.equals(file))) {
                return true;
            }
        }
        for (String file: commitTree.keySet()) {
            if (!stagingTree.containsKey(file)) {
                return true;
            }
        }

        return false;
    }

    public void commitGitletRepository(String log, String secondParent) {

        if (log.isBlank()) {
            System.out.println("Please enter a commit message.");
            return;
        }

        if (!existFileChanged()) {
            System.out.println("No changes added to the commit.");
            return;
        }

        Commit tmp = new Commit();
        tmp.setCommitTime(new Date());
        tmp.setMessage(log);
        tmp.setParent(branches.get(head));
        tmp.setSecondParent(secondParent);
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

    public void removeStagingFile(String fileName) {
        Commit headCommit = readObject(join(COMMITES_DIR, branches.get(head)), Commit.class);
        if (!stagingTree.containsKey(fileName) & !headCommit.getTrees().containsKey(fileName)) {
            System.out.println("No reason to remove the file.");
        }

        if (stagingTree.containsKey(fileName)) {
            stagingTree.remove(fileName);
        }

        if (headCommit.getTrees().containsKey(fileName)) {
            File removed = join(CWD, fileName);
            if (removed.exists()) {
                if (!removed.delete()) {
                    System.out.println("cant delete file!");
                }
            }
        }

        synchroniseRepository();
    }

    public void checkoutHeadFile(String fileName) {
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

    public void checkoutCommitFile(String commitId, String fileName) {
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

    private boolean existFileUntrackedInBrnachByName(String branchName) {
        return existFileUntrackedInCommitById(branches.get(branchName));
    }

    private boolean existFileUntrackedInCommitById(String commitid) {

        Commit headCommit = readObject(join(COMMITES_DIR, branches.get(head)), Commit.class);
        TreeMap<String, String> headCommitTree = headCommit.getTrees();

        Commit checkedCommit = readObject(join(COMMITES_DIR, commitid), Commit.class);
        TreeMap<String, String> checkedCommitTree = checkedCommit.getTrees();

        for (String file: plainFilenamesIn(CWD)) {
            if ((!headCommitTree.containsKey(file) && !stagingTree.containsKey(file))
                    && checkedCommitTree.containsKey(file)
            ) {
                return true;
            }
        }

        return false;
    }

    /**
     * @function change current area's contents to selected commit and change head branch's hash to
     * passed in id.
     * @param commitId
     */
    private void checkoutBranchById(String commitId) {

        if (existFileUntrackedInCommitById(commitId)) {
            String err0 = "There is an untracked file in the way; ";
            String err1 = "delete it, or add and commit it first.";
            System.out.println(err0 + err1);
            return;
        }

        // clear current dir's plainfiles.
        for (String file: plainFilenamesIn(CWD)) {
            File removed = join(CWD, file);
            if (!removed.delete()) {
                System.out.println("cant remove file!");
            }
        }

        Commit checkedCommit = readObject(join(COMMITES_DIR, commitId), Commit.class);
        stagingTree = checkedCommit.getTrees();
        branches.put(head, commitId);

        for (String file: stagingTree.keySet()) {
            File commitBlob = join(BLOB_DIR, stagingTree.get(file));
            if (!commitBlob.exists()) {
                System.out.println("Blob not exist!");
                return;
            }
            writeContents(join(CWD, file), readContents(commitBlob));
        }

        synchroniseRepository();
    }

    private void checkoutBranchByName(String branchName) {

        if (existFileUntrackedInBrnachByName(branchName)) {
            String err0 = "There is an untracked file in the way; ";
            String err1 = "delete it, or add and commit it first.";
            System.out.println(err0 + err1);
            return;
        }

        head = branchName;

        checkoutBranchById(branches.get(head));

        synchroniseRepository();
    }

    public void checkoutBranch(String branchName) {
        if (branchName.equals(head)) {
            System.out.println("No need to checkout the current branch.");
            return;
        }
        if (!branches.containsKey(branchName)) {
            System.out.println("No such branch exists.");
            return;
        }
        checkoutBranchByName(branchName);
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

    public void logCommits() {
        File commitFile = join(COMMITES_DIR, branches.get(head));

        // For debug.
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
        remoteRepo = readObject(REMOTEREPO_FILE, TreeMap.class);

    }

    public void createNewBranch(String branchName) {
        if (branches.keySet().contains(branchName)) {
            System.out.println("A branch with that name already exists.");
            return;
        }
        branches.put(branchName, branches.get(head));
        synchroniseRepository();
    }

    public void removeBranch(String branchName) {
        if (!branches.containsKey(branchName)) {
            System.out.println("A branch with that name does not exist.");
            return;
        }
        if (branches.containsKey(branchName) && branchName.equals(head)) {
            System.out.println("Cannot remove the current branch.");
            return;
        }
        branches.remove(branchName);
        synchroniseRepository();
    }

    private void printBranches() {
        System.out.println("=== Branches ===");
        for (String branch: branches.keySet()) {
            if (branch.equals(head)) {
                System.out.print("*");
            }
            System.out.println(branch);
        }
        System.out.println();
    }

    private void printStagedFiles() {
        System.out.println("=== Staged Files ===");

        List<String> workingTree = plainFilenamesIn(CWD);
        Commit headCommit = readObject(join(COMMITES_DIR, branches.get(head)), Commit.class);
        TreeMap<String, String> commitTree = headCommit.getTrees();

        for (String file: stagingTree.keySet()) {
            if (workingTree.contains(file) && !commitTree.containsKey(file)) {
                System.out.println(file);
            }
            File checked = join(CWD, file);
            if (workingTree.contains(file) && commitTree.containsKey(file)
                    && stagingTree.get(file).equals(sha1(readContents(checked)))
                    && !stagingTree.get(file).equals(commitTree.get(file))) {
                System.out.println(file);
            }
        }


        System.out.println();
    }

    private void printRemovedFiles() {
        System.out.println("=== Removed Files ===");
        List<String> workingTree = plainFilenamesIn(CWD);
        Commit headCommit = readObject(join(COMMITES_DIR, branches.get(head)), Commit.class);
        TreeMap<String, String> commitTree = headCommit.getTrees();

        for (String file: commitTree.keySet()) {
            if (!workingTree.contains(file) && !stagingTree.containsKey(file)) {
                System.out.println(file);
            }
        }
        System.out.println();
    }

    private void printModifiedFiles() {
        System.out.println("=== Modifications Not Staged For Commit ===");

        List<String> workingTree = plainFilenamesIn(CWD);
        Commit headCommit = readObject(join(COMMITES_DIR, branches.get(head)), Commit.class);
        TreeMap<String, String> commitTree = headCommit.getTrees();

        for (String file: commitTree.keySet()) {
            if (!workingTree.contains(file) && stagingTree.containsKey(file)) {
                System.out.printf("%s (deleted)\n", file);
            }
            File checked = join(CWD, file);
            if (workingTree.contains(file) && stagingTree.containsKey(file)
                    && stagingTree.get(file).equals(commitTree.get(file))
                    && !stagingTree.get(file).equals(sha1(readContents(checked)))
            ) {
                System.out.printf("%s (modified)\n", file);
            }
            if (workingTree.contains(file) && !stagingTree.containsKey(file)) {
                System.out.printf("%s (modified)\n", file);
            }
        }


        System.out.println();
    }

    private void printUntrackedFiles() {
        System.out.println("=== Untracked Files ===");

        List<String> workingTree = plainFilenamesIn(CWD);
        Commit headCommit = readObject(join(COMMITES_DIR, branches.get(head)), Commit.class);
        TreeMap<String, String> commitTree = headCommit.getTrees();

        for (String file: workingTree) {
            if (!stagingTree.containsKey(file) && !commitTree.containsKey(file)) {
                System.out.println(file);
            }
        }
        System.out.println();
    }

    public void printStatus() {
        printBranches();
        printStagedFiles();
        printRemovedFiles();
        printModifiedFiles();
        printUntrackedFiles();
    }

    public void resetByCommitId(String commitId) {
        boolean finded = false;
        List<String> files = plainFilenamesIn(COMMITES_DIR);
        String fullCommitId = null;
        for (String file: files) {

            if (finded && file.startsWith(commitId)) {
                System.out.println("there are more than two commit conforming the commitID!");
                return;
            }
            if (file.startsWith(commitId) || file.equals(commitId)) {
                finded = true;
                fullCommitId = file;
            }
        }
        if (!finded) {
            System.out.println("No commit with that id exists.");
            return;
        }

        checkoutBranchById(fullCommitId);

        synchroniseRepository();
    }

    public void globalLogCommit() {
        for (String commit: plainFilenamesIn(COMMITES_DIR)) {
            printCommitInfo(readObject(join(COMMITES_DIR, commit), Commit.class));
        }
    }

    private void checkBranchExist(String branchName) {
        if (!branches.containsKey(branchName)) {
            System.out.println("A branch with that name does not exist.");
            System.exit(0);
        }
    }

    private void checkBranchBeforeHead(String branchName) {
        String branchHash = branches.get(branchName);
        String tmpHash = branches.get(head);

        while (tmpHash != null) {
            if (branchHash.equals(tmpHash)) {
                System.out.println("Given branch is an ancestor of the current branch.");
                System.exit(0);
            }
            Commit tmp = readObject(join(COMMITES_DIR, tmpHash), Commit.class);
            tmpHash = tmp.getParent();

        }
    }

    private void checkBranchisHead(String branchName) {
        if (branchName.equals(head)) {
            System.out.println("Cannot merge a branch with itself.");
            System.exit(0);
        }
    }

    private void checkHeadBeforeBranch(String branchName) {
        String headHash = branches.get(head);
        String tmpHash = branches.get(branchName);

        while (tmpHash != null) {
            if (headHash.equals(tmpHash)) {
                System.out.println("Current branch fast-forwarded.");
                resetByCommitId(branches.get(branchName));
                System.exit(0);
            }

            Commit tmp = readObject(join(COMMITES_DIR, tmpHash), Commit.class);
            tmpHash = tmp.getParent();
        }
    }

    private void checkStagingClean() {

        Set<String> commitTree = getCommitByName(head).getTrees().keySet();

        for (String files: stagingTree.keySet()) {
            if (!commitTree.contains(files)) {
                System.out.println("You have uncommitted changes.");
                System.exit(0);
            }
        }

        for (String files: commitTree) {
            if (!stagingTree.containsKey(files)) {
                System.out.println("You have uncommitted changes.");
                System.exit(0);
            }
        }

    }

    private void getAllParents(Commit commit, Set<String> headParents) {


        if (commit.getParent() != null) {
            headParents.add(commit.getParent());
            getAllParents(getCommitById(commit.getParent()), headParents);
        }

        if (commit.getSecondParent() != null) {
            headParents.add(commit.getSecondParent());
            getAllParents(getCommitById(commit.getSecondParent()), headParents);
        }
    }

    private String getAncestor(Commit branchCommit, Set<String> headParents) {

        if (branchCommit.getParent() == null && branchCommit.getSecondParent() == null) {
            return null;
        }

        if (headParents.contains(branchCommit.getParent())) {
            return branchCommit.getParent();
        }

        if (headParents.contains(branchCommit.getSecondParent())) {
            return branchCommit.getSecondParent();
        }

        if (branchCommit.getParent() != null) {
            String parentId = branchCommit.getParent();
            String ancestor = getAncestor(getCommitById(parentId), headParents);
            if (ancestor != null) {
                return ancestor;
            }
        }

        if (branchCommit.getSecondParent() != null) {
            String secondParentId =  branchCommit.getSecondParent();
            String ancestor = getAncestor(getCommitById(secondParentId), headParents);
            if (ancestor != null) {
                return ancestor;
            }
        }

        return null;
    }

    private String getSplitCommitId(String branchName) {

        Commit headCommit = getCommitByName(head);
        Commit branchCommit = getCommitByName(branchName);

        Set<String> headParents = new TreeSet<>();
        getAllParents(headCommit, headParents);

        return getAncestor(branchCommit, headParents);
    }

    private boolean mergeDelete(Commit splitCommit, String branchName) {

        TreeMap<String, String> splitTree = splitCommit.getTrees();
        TreeMap<String, String> branchTree = getCommitByName(branchName).getTrees();
        TreeMap<String, String> headTree = getCommitByName(head).getTrees();

        boolean hasConflict = false;

        for (String file: splitTree.keySet()) {

            if ((branchTree.containsKey(file) && !headTree.containsKey(file))
                    && !branchTree.get(file).equals(splitTree.get(file))) {
                File fileInBranch = join(BLOB_DIR, branchTree.get(file));
                String mergedFileHash = mergeConflict(file, fileInBranch, null);
                stagingTree.put(file, mergedFileHash);
                hasConflict = true;
                continue;
            }
            if ((!branchTree.containsKey(file) && headTree.containsKey(file))
                    && !headTree.get(file).equals(splitTree.get(file))) {
                File fileInHead = join(BLOB_DIR, headTree.get(file));
                String mergedFileHash = mergeConflict(file, null, fileInHead);
                stagingTree.put(file, mergedFileHash);
                hasConflict = true;
                continue;
            }
            if (!branchTree.containsKey(file) & headTree.containsKey(file)) {
                stagingTree.remove(file);
                join(CWD, file).delete();
                continue;
            }
        }


        return hasConflict;
    }

    private String mergeConflict(String fileName, File branchFile, File headFile) {

        String branchFileContent = branchFile == null ? null : readContentsAsString(branchFile);
        String headFileContent = headFile == null ? null : readContentsAsString(headFile);
        String mergedContent = null;

        if (branchFile == null) {
            mergedContent =
                "<<<<<<< HEAD\n"
                + headFileContent
                + "=======\n"
                + ">>>>>>>\n";
        }

        if (headFile == null) {
            mergedContent =
                "<<<<<<< HEAD\n"
                + "=======\n"
                + branchFileContent
                + ">>>>>>>\n";
        }

        if (headFile != null & branchFile != null) {
            mergedContent =
                "<<<<<<< HEAD\n"
                + headFileContent
                + "=======\n"
                + branchFileContent
                + ">>>>>>>\n";
        }

        writeContents(join(CWD, fileName), mergedContent);
        return sha1(mergedContent);
    }

    private boolean mergeAdd(Commit splitCommit, String branchName) {

        TreeMap<String, String> splitTree = splitCommit.getTrees();
        TreeMap<String, String> branchTree = getCommitByName(branchName).getTrees();
        TreeMap<String, String> headTree = getCommitByName(head).getTrees();

        boolean hasConflict = false;

        for (String file: branchTree.keySet()) {
            if (!splitTree.containsKey(file) & !headTree.containsKey(file)) {
                writeContents(join(CWD, file), readContents(join(BLOB_DIR, branchTree.get(file))));
                stagingTree.put(file, branchTree.get(file));
            }

            if (!splitTree.containsKey(file) & headTree.containsKey(file)
                    & !branchTree.get(file).equals(headTree.get(file))
            ) {
                join(CWD, file).delete();
                File fileInBranch = join(BLOB_DIR, branchTree.get(file));
                File fileInHead = join(BLOB_DIR, headTree.get(file));
                String mergedFileHash = mergeConflict(file, fileInBranch, fileInHead);
                stagingTree.put(file, mergedFileHash);
                hasConflict = true;
            }
        }

        return hasConflict;
    }

    private boolean mergeModify(Commit splitCommit, String branchName) {

        TreeMap<String, String> splitTree = splitCommit.getTrees();
        TreeMap<String, String> branchTree = getCommitByName(branchName).getTrees();
        TreeMap<String, String> headTree = getCommitByName(head).getTrees();

        boolean hasConflict = false;

        for (String file: splitTree.keySet()) {
            if (splitTree.get(file).equals(branchTree.get(file))
                    & !splitTree.get(file).equals(headTree.get(file))
                    & branchTree.containsKey(file) & headTree.containsKey(file)
            ) {
                writeContents(join(CWD, file), readContents(join(BLOB_DIR, headTree.get(file))));
                stagingTree.put(file, headTree.get(file));
            }

            if (!splitTree.get(file).equals(branchTree.get(file))
                    & splitTree.get(file).equals(headTree.get(file))
                    & branchTree.containsKey(file) & headTree.containsKey(file)
            ) {
                writeContents(join(CWD, file), readContents(join(BLOB_DIR, branchTree.get(file))));
                stagingTree.put(file, branchTree.get(file));
            }
            if (!splitTree.get(file).equals(branchTree.get(file))
                    & !splitTree.get(file).equals(headTree.get(file))
                    & branchTree.containsKey(file) & headTree.containsKey(file)
            ) {
                File fileInBranch = join(BLOB_DIR, branchTree.get(file));
                File fileInHead = join(BLOB_DIR, headTree.get(file));
                String mergedFileHash = mergeConflict(file, fileInBranch, fileInHead);
                stagingTree.put(file, mergedFileHash);
                hasConflict = true;
            }
        }

        return hasConflict;

    }


    public void mergeBranch(String branchName) {
        checkBranchExist(branchName);
        checkBranchisHead(branchName);
        checkHeadBeforeBranch(branchName);
        checkBranchBeforeHead(branchName);
        checkStagingClean();

        if (existFileUntrackedInBrnachByName(branchName)) {
            String err0 = "There is an untracked file in the way; ";
            String err1 = "delete it, or add and commit it first.";
            System.out.println(err0 + err1);
            System.exit(0);
        }

        String splitPointId = getSplitCommitId(branchName);
        Commit splitCommit = getCommitById(splitPointId);


        boolean hasConflict = mergeAdd(splitCommit, branchName);
        hasConflict = mergeModify(splitCommit, branchName) | hasConflict;
        hasConflict = mergeDelete(splitCommit, branchName) | hasConflict;


        if (hasConflict) {
            System.out.println("Encountered a merge conflict.");
        }


        String log = String.format("Merged %s into %s.", branchName, head);
        commitGitletRepository(log, branches.get(branchName));

        synchroniseRepository();
    }
}
