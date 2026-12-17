package org.icpc.tools.contest.model.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.icpc.tools.contest.model.IAward;
import org.icpc.tools.contest.model.internal.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

@RunWith(JUnit4.class)
public class AwardUtilTest {

	private Contest createContest() throws Exception {
		Contest c = new Contest();
		Info info = new Info();
		info.add("id", "test");
		info.add("name", "Test");
		info.add("duration", "5:00:00");
		info.add("penalty_time", 20);
		c.add(info);

		JudgementType ac = new JudgementType();
		ac.add("id", "AC");
		ac.add("name", "Accepted");
		ac.add("penalty", false);
		ac.add("solved", true);
		c.add(ac);

		for (String gid : new String[] { "g1", "g2" }) {
			Group g = new Group();
			g.add("id", gid);
			g.add("name", gid);
			c.add(g);
		}
		for (String[] p : new String[][] { { "pA", "A", "1" }, { "pB", "B", "2" } }) {
			Problem prob = new Problem();
			prob.add("id", p[0]);
			prob.add("label", p[1]);
			prob.add("ordinal", Integer.parseInt(p[2]));
			c.add(prob);
		}
		// Standings: t1 (#1, 2 solved), t2 (#2, 1 solved @10m, FTS pA), t3 (#3, 1 solved @20m), t4 (#4, 0 solved)
		addTeam(c, "t1", "g1");
		addTeam(c, "t2", "g1");
		addTeam(c, "t3", "g2");
		addTeam(c, "t4", "g2");
		addSolve(c, "s1", "t2", "pA", "0:10:00");
		addSolve(c, "s2", "t1", "pA", "0:15:00");
		addSolve(c, "s3", "t1", "pB", "0:15:00");
		addSolve(c, "s4", "t3", "pA", "0:20:00");
		return c;
	}

	private void addTeam(Contest c, String id, String gid) throws Exception {
		Team t = new Team();
		t.add("id", id);
		t.add("name", id);
		t.add("group_ids", new String[] { gid });
		c.add(t);
	}

	private void addSolve(Contest c, String sid, String tid, String pid, String time) throws Exception {
		Submission s = new Submission();
		s.add("id", sid);
		s.add("team_id", tid);
		s.add("problem_id", pid);
		s.add("contest_time", time);
		c.add(s);
		Judgement j = new Judgement();
		j.add("id", "j-" + sid);
		j.add("submission_id", sid);
		j.add("judgement_type_id", "AC");
		j.add("start_contest_time", time);
		j.add("end_contest_time", time);
		c.add(j);
	}

	@Test
	public void testValidAwardsAndTiedMedals() throws Exception {
		Contest c = createContest();
		addTeam(c, "t5", "g2");
		addSolve(c, "s5", "t5", "pA", "0:10:00"); // tied with t2 at #2
		c.add(new Award(IAward.WINNER, "t1", "Champion"));
		c.add(new Award(IAward.MEDAL, "gold", new String[] { "t1", "t5" }, "Gold"));
		c.add(new Award(IAward.MEDAL, "silver", new String[] { "t2" }, "Silver"));
		c.add(new Award(IAward.MEDAL, "bronze", new String[] { "t3" }, "Bronze"));
		c.add(new Award(IAward.GROUP, "g1", new String[] { "t1" }, "g1 winner"));
		c.add(new Award(IAward.GROUP_HIGHLIGHT, "g2", new String[] { "t5" }, "g2 top"));
		c.add(new Award(IAward.FIRST_TO_SOLVE, "pA", new String[] { "t2" }, "FTS A"));
		c.add(new Award(IAward.FIRST_TO_SOLVE, "pB", new String[] { "t1" }, "FTS B"));
		assertTrue(AwardUtil.validateAwards(c).isEmpty());
	}

	@Test
	public void testOutdatedAwardsDetected() throws Exception {
		Contest c = createContest();
		c.add(new Award(IAward.WINNER, "t2", "Champion"));
		c.add(new Award(IAward.MEDAL, "gold", new String[] { "t2" }, "Gold"));
		c.add(new Award(IAward.MEDAL, "silver", new String[] { "t1" }, "Silver"));
		c.add(new Award(IAward.MEDAL, "bronze", new String[] { "t4" }, "Bronze"));
		c.add(new Award(IAward.GROUP_HIGHLIGHT, "g1", new String[] { "t2" }, "g1 top"));
		c.add(new Award(IAward.FIRST_TO_SOLVE, "pA", new String[] { "t1" }, "FTS A")); // wrong + missing pB
		assertEquals(7, AwardUtil.validateAwards(c).size());
	}
}
