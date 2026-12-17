package org.icpc.tools.contest.model.internal;

import org.icpc.tools.contest.model.IProblemSummary;
import org.icpc.tools.contest.model.IProblemData;
import org.icpc.tools.contest.model.Status;

public class ProblemSummary implements IProblemSummary {
	private int numPending;
	private long pendingTime;
	private int numSolved;
	private long solvedTime;
	private int numFailed;
	private long failedTime;

	public ProblemSummary() {
		super();
	}

	@Override
	public int getNumPending() {
		return numPending;
	}

	@Override
	public long getPendingContestTime() {
		return failedTime;
	}

	@Override
	public int getNumSolved() {
		return numSolved;
	}

	@Override
	public long getSolvedContestTime() {
		return failedTime;
	}

	@Override
	public int getNumFailed() {
		return numFailed;
	}

	@Override
	public long getFailedContestTime() {
		return failedTime;
	}

	@Override
	public int getNumSubmissions() {
		return numPending + numFailed + numSolved;
	}

	public void addResult(IProblemData result) {
		if (result == null)
			return;

		if (result.getNumSubmissions() == 0)
			return;

		Status resultStatus = result.getStatus();
		if (resultStatus == null || resultStatus == Status.UNATTEMPTED)
			return;

		if (resultStatus == Status.SUBMITTED) {
			numPending++;
			pendingTime = Math.max(pendingTime, result.getContestTime());
		} else if (result.isSolved()) {
			numSolved++;
			solvedTime = Math.max(solvedTime, result.getContestTime());
		} else if (resultStatus == Status.FAILED) {
			numFailed++;
			failedTime = Math.max(failedTime, result.getContestTime());
		}
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof ProblemSummary))
			return false;

		ProblemSummary ps = (ProblemSummary) obj;
		if (numPending != ps.numPending)
			return false;
		if (numSolved != ps.numSolved)
			return false;
		if (numFailed != ps.numFailed)
			return false;
		return true;
	}

	@Override
	public int hashCode() {
		return numSolved + numFailed * 7 + numPending * 49;
	}

	@Override
	public String toString() {
		return "ProblemSummary [" + numPending + ", " + numSolved + ", " + numFailed + "]";
	}
}