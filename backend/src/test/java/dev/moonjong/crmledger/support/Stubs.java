package dev.moonjong.crmledger.support;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;

/** WireMock 스텁 도우미(경로는 IntegrationTestBase의 base-url 기준). */
public final class Stubs {

    public static final String JUSO = "/juso/addrlink/addrLinkApi.do";
    public static final String RECAP = "/1613000/BldRgstHubService/getBrRecapTitleInfo";
    public static final String TITLE = "/1613000/BldRgstHubService/getBrTitleInfo";
    public static final String LAND = "/vworld/ned/data/getLandUseAttr";

    private Stubs() {
    }

    public static ResponseDefinitionBuilder json(String body) {
        return aResponse().withStatus(200).withHeader("Content-Type", "application/json;charset=UTF-8").withBody(body);
    }

    public static ResponseDefinitionBuilder fixture(String name) {
        return json(Fixtures.text(name));
    }

    public static void stub(WireMockServer wm, String path, ResponseDefinitionBuilder response) {
        wm.stubFor(get(urlPathEqualTo(path)).willReturn(response));
    }

    /** 성암로 301 정상 흐름: 주소 1건, 총괄표제부 0건, 표제부 1건, 토지이용계획(PNU 맞춤) 10건. */
    public static void seongamHappyPath(WireMockServer wm) {
        stub(wm, JUSO, fixture("juso_seongam301.json"));
        stub(wm, RECAP, fixture("bldr_recap_empty_string.json"));
        stub(wm, TITLE, fixture("bldr_title_single_object.json"));
        stub(wm, LAND, json(Fixtures.landUseFor("1144012700115950000")));
    }
}
