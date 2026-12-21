package org.icpc.tools.contest.model;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Paint;

import org.icpc.tools.contest.model.IContest.ScoreboardType;

public class ICPCColors {
	public static final Color PENDING_COLOR = new Color(66, 114, 245);
	public static final Color SOLVED_COLOR = new Color(0, 230, 0);
	public static final Color FAILED_COLOR = new Color(240, 0, 0);
	public static final Color FIRST_TO_SOLVE_COLOR = new Color(0, 100, 0);

	private static final Color SCORING_MID_COLOR = new Color(230, 230, 0).darker();

	private static final int CCOUNT = 15;
	private static final Color[] PENDING = getColorsBetween(PENDING_COLOR, alphaDarker(PENDING_COLOR, 128, 0.5f),
			CCOUNT);
	private static final Color[] SOLVED = getColorsBetween(SOLVED_COLOR, alphaDarker(SOLVED_COLOR, 128, 0.5f), CCOUNT);
	private static final Color[] FAILED = getColorsBetween(FAILED_COLOR, alphaDarker(FAILED_COLOR, 128, 0.5f), CCOUNT);
	private static final Color[] FIRST_TO_SOLVE = getColorsBetween(FIRST_TO_SOLVE_COLOR,
			alphaDarker(FIRST_TO_SOLVE_COLOR, 128, 0.5f), CCOUNT);

	static class MyGradientPaint extends GradientPaint {
		private final int hash;

		public MyGradientPaint(int hash, float x1, float y1, Color color1, float x2, float y2, Color color2) {
			super(x1, y1, color1, x2, y2, color2);
			this.hash = hash;
		}

		@Override
		public int hashCode() {
			return hash;
		}
	}

	public static Color[] colorText = getColorsBetween(Color.darkGray, Color.white, CCOUNT);

	private static Color darker(Color c, float f) {
		return new Color(Math.max((int) (c.getRed() * f), 0), Math.max((int) (c.getGreen() * f), 0),
				Math.max((int) (c.getBlue() * f), 0));
	}

	public static Color alphaDarker(Color c, int alpha, float f) {
		return new Color(Math.max((int) (c.getRed() * f), 0), Math.max((int) (c.getGreen() * f), 0),
				Math.max((int) (c.getBlue() * f), 0), alpha);
	}

	private static Color[] getColorsBetween(Color c1, Color c2, int steps) {
		Color[] colors = new Color[steps];
		float[] c1rgb = c1.getRGBComponents(null);
		float[] c2rgb = c2.getRGBComponents(null);

		float[] f = new float[4];
		for (int i = 0; i < steps; i++) {
			float x = (i / (float) (steps - 1));
			for (int j = 0; j < 4; j++) {
				f[j] = c1rgb[j] * (1f - x) + c2rgb[j] * x;
			}
			colors[i] = new Color(f[0], f[1], f[2], f[3]);
		}
		return colors;
	}

	/*private static Color getColorBetween(Color c1, Color c2, float percent) {
		float[] c1rgb = c1.getRGBComponents(null);
		float[] c2rgb = c2.getRGBComponents(null);
	
		float[] f = new float[4];
		for (int j = 0; j < 4; j++) {
			f[j] = c1rgb[j] * (1f - percent) + c2rgb[j] * percent;
		}
		return new Color(f[0], f[1], f[2], f[3]);
	}*/

	private static Color getColorBetween(Color c1, Color c2, Color c3, float percent) {
		float[] c1rgb = c1.getRGBComponents(null);
		float[] c2rgb = c2.getRGBComponents(null);
		float[] c3rgb = c3.getRGBComponents(null);

		float[] f = new float[4];
		for (int j = 0; j < 4; j++) {
			if (percent <= 0.5) {
				f[j] = c1rgb[j] * (1f - percent * 2f) + c2rgb[j] * percent * 2f;
			} else {
				f[j] = c2rgb[j] * (1f - (percent - 0.5f) * 2f) + c3rgb[j] * (percent - 0.5f) * 2f;
			}
		}
		return new Color(f[0], f[1], f[2], f[3]);
	}

	/**
	 * Return a contrasting color to the given color.
	 *
	 * @param color
	 * @return a contrasting color
	 */
	public static Color getContrastColor(Color color) {
		if (color == null)
			return Color.WHITE;
		long y = (299 * color.getRed() + 587 * color.getGreen() + 114 * color.getBlue()) / 1000;
		return y >= 128 ? Color.BLACK : Color.WHITE;
	}

	public static Paint getPaint(IContest contest, IProblem problem, IProblemData pd, int h, long time) {
		Color c = null;
		int i = -1;

		int k = 0;
		boolean isRecent = ContestUtil.isRecent(contest, pd);
		if (isRecent) {
			// flash more than once per second
			k = (int) ((time * 45.0 / 1000.0) % (ICPCColors.CCOUNT * 2));
			if (k > (ICPCColors.CCOUNT - 1))
				k = (ICPCColors.CCOUNT * 2 - 1) - k;
		} else
			k = ICPCColors.CCOUNT / 3;

		if (pd.isSolved()) {
			if (pd.isFirstToSolve()) {
				i = 110 + k;
				c = FIRST_TO_SOLVE[k];
			} else {
				i = 110 + k;

				Float percent = null;
				if (contest.getScoreboardType() == ScoreboardType.SCORE && problem.getMaxScore() != null) {
					percent = (float) Math.min(pd.getScore() / problem.getMaxScore(), 1);
				}
				if (percent != null) {
					c = getColorBetween(ICPCColors.FAILED_COLOR, ICPCColors.SCORING_MID_COLOR, ICPCColors.SOLVED_COLOR,
							percent);
				} else {
					c = ICPCColors.SOLVED[k];
				}
			}
		} else if (pd.getNumPending() > 0) {
			i = 10 + k;
			c = ICPCColors.PENDING[k];
		} else { // failed submission
			i = 140 + k;
			c = ICPCColors.FAILED[k];
		}

		if (c == null || !isRecent)
			return c;

		return new MyGradientPaint(i, 0, 0, c, 0, h, darker(c, 0.55f));
	}

	public static Paint getPaint(IContest contest, ISubmission sub, int h, long time) {
		Color c = null;
		int i = -1;

		int k = 0;
		boolean isRecent = ContestUtil.isRecent(contest, sub);
		if (isRecent) {
			// flash more than once per second
			k = (int) ((time * 45.0 / 1000.0) % (ICPCColors.CCOUNT * 2));
			if (k > (ICPCColors.CCOUNT - 1))
				k = (ICPCColors.CCOUNT * 2 - 1) - k;
		} else
			k = ICPCColors.CCOUNT / 3;
		if (contest.isSolved(sub)) {
			if (contest.isFirstToSolve(sub)) {
				i = 110 + k;
				c = FIRST_TO_SOLVE[k];
			} else {
				i = 110 + k;

				c = ICPCColors.SOLVED[k];
			}
		} else if (!contest.isJudged(sub)) {
			i = 10 + k;
			c = ICPCColors.PENDING[k];
		} else { // failed submission
			i = 140 + k;
			c = ICPCColors.FAILED[k];
		}

		if (c == null || !isRecent)
			return c;

		return new MyGradientPaint(i, 0, 0, c, 0, h, darker(c, 0.55f));
	}

	public static Paint getPaint(IContest contest, boolean isSolved, int h, long contestTime, long time) {
		Color c = null;
		int i = -1;

		int k = 0;
		boolean isRecent = ContestUtil.isRecent(contest, contestTime);
		if (isRecent) {
			// flash more than once per second
			k = (int) ((time * 45.0 / 1000.0) % (ICPCColors.CCOUNT * 2));
			if (k > (ICPCColors.CCOUNT - 1))
				k = (ICPCColors.CCOUNT * 2 - 1) - k;
		} else
			k = ICPCColors.CCOUNT / 3;
		if (isSolved) {
			i = 110 + k;
			c = ICPCColors.SOLVED[k];
		} else {
			i = 10 + k;
			c = ICPCColors.PENDING[k];
		}

		if (c == null || !isRecent)
			return c;

		return new MyGradientPaint(i, 0, 0, c, 0, h, darker(c, 0.55f));
	}
}