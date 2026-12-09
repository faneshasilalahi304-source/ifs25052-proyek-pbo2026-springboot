package org.delcom.ifs25052proyekpbo2026springboot.adapter.ai;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;

public interface AiHttpTransport {

    AiHttpResponse post(String url, Map<String, String> headers, String body, Duration timeout) throws IOException;
}
