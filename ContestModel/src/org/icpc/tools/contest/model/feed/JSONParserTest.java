package org.icpc.tools.contest.model.feed;

import static org.junit.Assert.*;

import java.io.StringWriter;
import java.math.BigDecimal;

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

	@Test
	public void typedModePreservesNestedValuesAndNumericPrecisionWhenRewritten() throws Exception {
		String text = "{\"nested\":{\"a\\\"b\":\"literal\\\\n and \\u00e5\"},"
				+ "\"values\":[true,null,123,\"123\",1.2345678901234567890123456789,9007199254740993]}";
		JsonObject parsed = new JSONParser(text, true).readObject();
		StringWriter output = new StringWriter();
		new JSONWriter(output).writeObject(parsed);
		JsonObject rewritten = new JSONParser(output.toString(), true).readObject();
		assertEquals("literal\\n and å", rewritten.getJsonObject("nested").getString("a\"b"));
		Object[] values = rewritten.getArray("values");
		assertEquals(Boolean.TRUE, values[0]);
		assertNull(values[1]);
		assertEquals(new BigDecimal("123"), values[2]);
		assertEquals("123", values[3]);
		assertEquals(new BigDecimal("1.2345678901234567890123456789"), values[4]);
		assertEquals(new BigDecimal("9007199254740993"), values[5]);
	}

	@Test
	public void numericGettersAcceptTypedNumbers() {
		JsonObject object = new JSONParser("{\"integer\":42,\"long\":1700000000000,\"decimal\":1.25}", true).readObject();
		assertEquals(42, object.getInt("integer"));
		assertEquals(1700000000000L, object.getLong("long"));
		assertEquals(1.25, object.getDouble("decimal"), 0);
		assertEquals(-1, object.getInt("missing"));
	}

	@Test
	public void typedModeKeepsNullAndStringValuesDistinct() {
		JsonObject object = new JSONParser("{\"nullValue\":null,\"text\":\"null\",\"number\":1}", true).readObject();
		assertTrue(object.isNull("nullValue"));
		assertTrue(object.isNull("missing"));
		assertEquals("null", object.getString("text"));
		assertFalse(object.isNull("number"));
	}
}
