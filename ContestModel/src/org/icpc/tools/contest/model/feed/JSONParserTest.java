package org.icpc.tools.contest.model.feed;

import static org.junit.Assert.*;


import org.junit.Test;

public class JSONParserTest {
	@Test
	public void unescapesUnicodeAtDifferentPositions() {
		assertEquals("å", JSONParser.unescape("\\u00e5"));
		assertEquals("prefix åäö suffix", JSONParser.unescape("prefix \\u00e5\\u00e4\\u00f6 suffix"));
		assertEquals("😀", JSONParser.unescape("\\ud83d\\ude00"));
	}

}
