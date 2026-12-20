package org.delcom.ifs25039springbootjam.adapter.ai;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji parser dan serializer JSON minimal SimpleJson hingga 100% branch. */
class SimpleJsonTest {

    @Test
    @SuppressWarnings("unchecked")
    void parsesAndQuotesAllJsonTypesAndEscapes() {
        String quoted = SimpleJson.quote("a\"b\\c\nd\re\tf\u0001");
        assertThat(quoted).isEqualTo("\"a\\\"b\\\\c\\nd\\re\\tf\\u0001\"");

        String input = """
                {
                  "obj": {},
                  "arr": [],
                  "str": "halo \\" \\\\ \\/ \\b \\f \\n \\r \\t \\u0041",
                  "num": -12.5,
                  "b1": true,
                  "b2": false,
                  "nil": null,
                  "list": [1, 2]
                }
                """;
        Map<String, Object> parsed = (Map<String, Object>) SimpleJson.parse(input);
        assertThat((Map<?, ?>) parsed.get("obj")).isEmpty();
        assertThat((List<?>) parsed.get("arr")).isEmpty();
        assertThat(parsed.get("str")).isEqualTo("halo \" \\ / \b \f \n \r \t A");
        assertThat(parsed.get("num")).isEqualTo(-12.5);
        assertThat(parsed.get("b1")).isEqualTo(Boolean.TRUE);
        assertThat(parsed.get("b2")).isEqualTo(Boolean.FALSE);
        assertThat(parsed.get("nil")).isNull();
        assertThat(SimpleJson.parse("42")).isEqualTo(42.0);
    }

    @Test
    void rejectsMalformedJsonTokens() {
        assertThatThrownBy(() -> SimpleJson.parse("   ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SimpleJson.parse("{} extra")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SimpleJson.parse("{1:2}")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SimpleJson.parse("{\"a\" 1}")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SimpleJson.parse("{\"a\":1;}")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SimpleJson.parse("[1;2]")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SimpleJson.parse("{")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SimpleJson.parse("\"\\u12\"")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SimpleJson.parse("\"\\x\"")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SimpleJson.parse("tru")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SimpleJson.parse("xyz")).isInstanceOf(IllegalArgumentException.class);
    }
}
