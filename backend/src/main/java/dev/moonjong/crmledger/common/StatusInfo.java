package dev.moonjong.crmledger.common;

/** 응답 봉투의 status 객체: {"code":"OK","message":"..."} */
public record StatusInfo(StatusCode code, String message) {

    public static StatusInfo of(StatusCode code) {
        return new StatusInfo(code, code.defaultMessage());
    }

    public static StatusInfo of(StatusCode code, String message) {
        return new StatusInfo(code, message == null || message.isBlank() ? code.defaultMessage() : message);
    }
}
