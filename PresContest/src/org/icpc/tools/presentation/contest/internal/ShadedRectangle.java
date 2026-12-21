package org.icpc.tools.presentation.contest.internal;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Transparency;
import java.awt.geom.GeneralPath;
import java.awt.image.BufferedImage;
import java.util.HashMap;

import org.icpc.tools.contest.model.ICPCColors;
import org.icpc.tools.contest.model.IContest;
import org.icpc.tools.contest.model.IProblem;
import org.icpc.tools.contest.model.IProblemData;
import org.icpc.tools.contest.model.ISubmission;
import org.icpc.tools.presentation.contest.internal.scoreboard.AbstractScoreboardPresentation;

/**
 * Utility class from drawing shaded rectangles.
 */
public class ShadedRectangle {
	private static final int ARC = 7;
	private static final Color BG = new Color(40, 40, 40);
	// private static final Color BG = new Color(54, 54, 54, 175);
	private static final Color BG_TEXT = new Color(196, 196, 196, 175);

	private static HashMap<Integer, Image> map = new HashMap<>();

	public static void drawRoundRect(Graphics2D g, int x, int y, int w, int h, IContest contest,
			IProblemData problemData, IProblem problem, long time, String s) {
		Paint paint = ICPCColors.getPaint(contest, problem, problemData, h, time);
		Color outline = null;
		if (problemData.isFirstToSolve())
			outline = ICPCColors.SOLVED_COLOR;

		drawRoundRect(g, x, y, w, h, paint, outline, s);
	}

	public static void drawRoundRect(Graphics2D g, int x, int y, int w, int h, IContest contest, boolean isSolved,
			long contestTime, long time, String s) {
		Paint paint = ICPCColors.getPaint(contest, isSolved, h, contestTime, time);
		drawRoundRect(g, x, y, w, h, paint, null, s);
	}

	public static void drawRoundRect(Graphics2D g, int x, int y, int w, int h, IContest contest, ISubmission submission,
			long time, String s) {

		Paint paint = ICPCColors.getPaint(contest, submission, h, time);
		Color outline = null;

		if (contest.isFirstToSolve(submission))
			outline = ICPCColors.SOLVED_COLOR;

		drawRoundRect(g, x, y, w, h, paint, outline, s);
	}

	public static void drawRoundRect(Graphics2D g, int x, int y, int w, int h, Paint paint) {
		drawRoundRect(g, x, y, w, h, paint, null, null);
	}

	public static void drawRoundRectPlain(Graphics2D g, int x, int y, int w, int h, String s) {
		drawRoundRect(g, x, y, w, h, null, null, s);
	}

	private static int getKey(int w, int h, Paint paint, Color outline, String s) {
		int key = w + 31 * h;
		if (s != null)
			key = key + 31 * 31 * s.hashCode();
		if (paint != null)
			key = key * 31 + paint.hashCode();
		if (outline != null)
			key = key * 31 + outline.hashCode();
		return key;
	}

	public static void drawRoundRect(Graphics2D g, int x, int y, int w, int h, Paint paint, Color outline, String s) {
		int key = getKey(w, h, paint, outline, s);
		Image image = map.get(key);
		if (image != null) {
			g.drawImage(image, x, y, null);
			return;
		}
		image = createRoundRect(w, h, paint, outline, s);
		map.put(key, image);
		g.drawImage(image, x, y, null);
	}

	private static Image createRoundRect(int ww, int hh, Paint paint, Color outline, String s) {
		Image image = new BufferedImage(ww, hh, Transparency.TRANSLUCENT);
		Graphics2D g = (Graphics2D) image.getGraphics();
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);

		int h = hh;
		int w = ww;
		if (outline != null) {
			g.translate(1, 1);
			w -= 2;
			h -= 2;
		}

		GeneralPath gp = new GeneralPath();
		gp.moveTo(ARC, 0);
		gp.lineTo(w - ARC, 0);
		gp.quadTo(w, 0, w, ARC);
		gp.lineTo(w, h - ARC);
		gp.quadTo(w, h, w - ARC, h);
		gp.lineTo(ARC, h);
		gp.quadTo(0, h, 0, h - ARC);
		gp.lineTo(0, ARC);
		gp.quadTo(0, 0, ARC, 0);
		gp.closePath();

		if (paint == null)
			g.setPaint(BG);
		else
			g.setPaint(paint);
		g.fill(gp);

		if (outline != null) {
			g.setColor(outline);
			g.setStroke(new BasicStroke(2));
			g.draw(gp);
			g.setStroke(new BasicStroke(1));
		}

		if (s != null) {
			if (paint == null) {
				g.setFont(AbstractScoreboardPresentation.problemFont);
				FontMetrics fm = g.getFontMetrics();

				g.setColor(BG_TEXT);
				g.drawString(s, (w - fm.stringWidth(s)) / 2, (h + fm.getHeight()) / 2 - fm.getDescent() + 1);
			} else {
				g.setFont(AbstractScoreboardPresentation.statusFont);
				FontMetrics fm = g.getFontMetrics();

				if (paint == ICPCColors.PENDING_COLOR)
					g.setColor(Color.BLACK);
				else
					g.setColor(Color.white);
				g.drawString(s, (w - fm.stringWidth(s)) / 2, h / 2 + fm.getHeight() / 2 - fm.getDescent() + 1);
			}
		}

		g.dispose();

		return image;
	}
}