package com.fajekrina.sduir.foundation.sdui.contract.rule;

import com.fajekrina.sduir.foundation.sdui.contract.conformance.TemplateAuthoringConformance;
import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;
import org.junit.jupiter.api.Test;

/// The documents the server conformance kit sends are valid for this contract.
class KitDocumentsTest {
    @Test
    void theKitsTemplateIsValid() {
        new SpecContract().validateTemplate(SduiJson.parse(TemplateAuthoringConformance.templateDocument("Kit")));
    }
}
