package org.icpc.tools.contest.model.internal;

import org.icpc.tools.contest.model.ITeam;
import org.icpc.tools.contest.model.ITeamResult;
import org.icpc.tools.contest.model.feed.RelativeTime;

public class TeamResult implements ITeamResult {
	private ITeam team;
	private long penalty;
	private int numSolved;
	private long lastSolution;
	private double score;

	public TeamResult(ITeam team, int numSolved2, long penalty2, double score2, long lastSolution2) {
		this.team = team;
		this.numSolved = numSolved2;
		this.penalty = penalty2;
		this.score = score2;
		this.lastSolution = lastSolution2;
	}

	@Override
	public ITeam getTeam() {
		return team;
	}

	public void setPenalty(long penalty) {
		this.penalty = penalty;
	}

	@Override
	public long getTime() {
		return penalty;
	}

	public void setNumSolved(int numSolved) {
		this.numSolved = numSolved;
	}

	@Override
	public int getNumSolved() {
		return numSolved;
	}

	@Override
	public long getLastSolutionTime() {
		return lastSolution;
	}

	@Override
	public double getScore() {
		return score;
	}

	@Override
	public String toString() {
		return "TeamResult [" + numSolved + ", " + RelativeTime.format(penalty) + ", " + RelativeTime.format(lastSolution)
				+ ", " + score + "]";
	}
}