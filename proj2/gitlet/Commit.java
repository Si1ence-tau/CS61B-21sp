package gitlet;


import java.io.Serializable;
import java.util.Date;
import java.util.TreeMap;

import static gitlet.Utils.*;

/** Represents a gitlet commit object.
 *
 *  does at a high level.
 *
 *  @author Tau
 */
public class Commit implements Serializable {
    /**
     *
     * List all instance variables of the Commit class here with a useful
     * comment above them describing what that variable represents and how that
     * variable is used. We've provided one example for `message`.
     */

    /** The message of this Commit. */
    private String message;

    private Date commitTime;
    private TreeMap<String, String> trees;
    private String parent;


    private String secondParent;

    public String getMessage() {
        return message;
    }

    public Date getCommitTime() {
        return commitTime;
    }

    public TreeMap<String, String> getTrees() {
        return trees;
    }

    public String getParent() {
        return parent;
    }

    public String getSecondParent() {
        return secondParent;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setCommitTime(Date commitTime) {
        this.commitTime = commitTime;
    }

    public void setTrees(TreeMap<String, String> trees) {
        this.trees = trees;
    }

    public void setParent(String parent) {
        this.parent = parent;
    }

    public void setSecondParent(String secondParent) {
        this.secondParent = secondParent;
    }

    public Commit() {
        this.message = "initial commit";
        this.commitTime = new Date(0);
        this.trees = new TreeMap<>();
        this.parent = null;
        this.secondParent = null;
    }



}
