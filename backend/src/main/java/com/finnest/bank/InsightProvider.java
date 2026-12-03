package com.finnest.bank;

import java.util.List;

public interface InsightProvider {

    List<Insight> build(InsightContext ctx);
}
