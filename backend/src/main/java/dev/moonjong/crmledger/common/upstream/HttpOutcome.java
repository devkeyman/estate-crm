package dev.moonjong.crmledger.common.upstream;

/** HTTP 1회(재시도 포함) 결과. 전송 오류면 httpStatus가 null이고 error가 채워진다. */
public record HttpOutcome(Integer httpStatus, byte[] body, boolean timeout, Exception error, int elapsedMs, int attempts) {

    public boolean transportError() {
        return error != null;
    }

    public boolean is2xx() {
        return httpStatus != null && httpStatus >= 200 && httpStatus < 300;
    }
}
