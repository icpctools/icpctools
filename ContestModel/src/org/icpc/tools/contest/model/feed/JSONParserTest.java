package org.icpc.tools.contest.model.feed;

import static org.junit.Assert.*;

import java.io.StringWriter;

import org.icpc.tools.contest.model.feed.JSONParser.JsonObject;
import org.junit.Test;

public class JSONParserTest {
	@Test
	public void unescapesUnicodeAtDifferentPositions() {
		assertEquals("å", JSONParser.unescape("\\u00e5"));
		assertEquals("prefix åäö suffix", JSONParser.unescape("prefix \\u00e5\\u00e4\\u00f6 suffix"));
		assertEquals("😀", JSONParser.unescape("\\ud83d\\ude00"));
	}

	@Test
	public void defaultModeKeepsNumbersAsStrings() {
		JsonObject object = new JSONParser("{\"integer\":42,\"decimal\":1.25,\"text\":\"42\"}").readObject();
		assertEquals("42", object.get("integer"));
		assertEquals("1.25", object.get("decimal"));
		assertEquals("42", object.getString("text"));
		assertEquals(42, object.getInt("integer"));
	}

	@Test
	public void stringObjectsPreserveEscapesAndUnicodeWhenRewritten() throws Exception {
		JsonObject values = new JsonObject();
		values.put("a\"b", "literal\\n and \"quotes\" åäö 😀");
		values.put("path", "C:\\temp\\photos");
		values.put("text", "123");
		StringWriter output = new StringWriter();
		new JSONWriter(output).writeObject(values);
		JsonObject parsed = new JSONParser(output.toString()).readObject();
		assertEquals(values.get("a\"b"), parsed.getString("a\"b"));
		assertEquals(values.get("path"), parsed.getString("path"));
		assertEquals("123", parsed.getString("text"));
		StringWriter rewritten = new StringWriter();
		new JSONWriter(rewritten).writeObject(parsed);
		assertEquals(output.toString(), rewritten.toString());
	}

}
