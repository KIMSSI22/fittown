package com.fittown.backend.chat.service;

import com.fittown.backend.chat.dto.ChatResponse;
import com.fittown.backend.chat.kakao.DriveResult;
import com.fittown.backend.chat.kakao.KakaoLocalClient;
import com.fittown.backend.chat.kakao.KakaoNaviClient;
import com.fittown.backend.chat.kakao.KakaoPoint;
import jakarta.annotation.PreDestroy;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.stereotype.Service;

/** 두 곳 사이의 자동차 이동 시간을 시간대별로 비교해서 얼마나 막히는지 답한다 */
@Service
public class TrafficService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("M월 d일(E)", Locale.KOREAN);
    private static final LocalTime MORNING = LocalTime.of(8, 0);
    private static final LocalTime DAYTIME = LocalTime.of(14, 0);
    private static final LocalTime EVENING = LocalTime.of(18, 30);
    private static final LocalTime DAWN = LocalTime.of(4, 0);   // 차가 거의 없는 시간. 막히는 정도의 기준

    private final KakaoLocalClient kakaoLocalClient;
    private final KakaoNaviClient kakaoNaviClient;
    private final ExecutorService executor = Executors.newFixedThreadPool(5);

    public TrafficService(KakaoLocalClient kakaoLocalClient, KakaoNaviClient kakaoNaviClient) {
        this.kakaoLocalClient = kakaoLocalClient;
        this.kakaoNaviClient = kakaoNaviClient;
    }

    public ChatResponse answer(String originName, String destinationName) {
        Optional<KakaoPoint> from = kakaoLocalClient.findPoint(originName);
        Optional<KakaoPoint> to = kakaoLocalClient.findPoint(destinationName);
        if (from.isEmpty() || to.isEmpty()) {
            return ChatResponse.text("'" + (from.isEmpty() ? originName : destinationName)
                    + "' 위치를 대전에서 찾지 못했어요. 대전역, 충남대처럼 장소 이름으로 물어봐 주세요.");
        }

        LocalDate day = nextWeekday(LocalDate.now(KST));
        var now = drive(from.get(), to.get(), null, null);
        var morning = drive(from.get(), to.get(), day, MORNING);
        var daytime = drive(from.get(), to.get(), day, DAYTIME);
        var evening = drive(from.get(), to.get(), day, EVENING);
        var dawn = drive(from.get(), to.get(), day, DAWN);
        List<Optional<DriveResult>> results = joinAll(List.of(now, morning, daytime, evening, dawn));
        if (results.stream().anyMatch(Optional::isEmpty)) {
            return ChatResponse.text("두 곳 사이의 자동차 길을 찾지 못했어요. 너무 가깝거나 차로 갈 수 없는 곳일 수 있어요.");
        }

        List<Integer> sec = results.stream().map(r -> r.get().durationSec()).toList();
        String message = from.get().name() + " → " + to.get().name() + ", 자동차로 약 "
                + String.format("%.1fkm", results.get(0).get().distanceM() / 1000.0) + "예요.\n"
                + verdict(sec.get(1), sec.get(3), sec.get(4)) + "\n"
                + "· 지금: " + time(sec.get(0)) + "\n"
                + "· 출근 시간(오전 8시): " + time(sec.get(1)) + "\n"
                + "· 낮(오후 2시): " + time(sec.get(2)) + "\n"
                + "· 퇴근 시간(오후 6시 30분): " + time(sec.get(3)) + "\n"
                + "· 안 막힐 때(새벽 4시): " + time(sec.get(4));
        return new ChatResponse(message, List.of(),
                "카카오모빌리티 길찾기 결과예요. '지금'을 뺀 시간은 " + day.format(DATE)
                        + "의 예상이라 실제와 다를 수 있어요. 막히는 정도는 새벽 4시와 비교한 FitTown 기준이에요.");
    }

    private CompletableFuture<Optional<DriveResult>> drive(KakaoPoint from, KakaoPoint to, LocalDate day, LocalTime time) {
        return CompletableFuture.supplyAsync(
                () -> kakaoNaviClient.drive(from, to, day == null ? null : day.atTime(time)), executor);
    }

    private static <T> List<T> joinAll(List<CompletableFuture<T>> futures) {
        try {
            return futures.stream().map(CompletableFuture::join).toList();
        } catch (CompletionException e) {
            if (e.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw e;
        }
    }

    /** 출퇴근 시간 중 더 오래 걸리는 쪽이 새벽보다 1.5배 이상이면 많이, 1.2배 이상이면 조금 막힌다고 본다 */
    static String verdict(int morningSec, int eveningSec, int dawnSec) {
        double ratio = (double) Math.max(morningSec, eveningSec) / Math.max(dawnSec, 1);
        String when = morningSec > eveningSec ? "출근 시간" : "퇴근 시간";
        if (ratio >= 1.5) {
            return when + "에 많이 막히는 편이에요.";
        }
        if (ratio >= 1.2) {
            return when + "에 조금 막히는 편이에요.";
        }
        return "출퇴근 시간에도 크게 막히지 않는 편이에요.";
    }

    /** 내일부터 가장 가까운 화, 수, 목요일. 월요일과 금요일은 평소보다 더 막힐 수 있어서 뺀다 */
    static LocalDate nextWeekday(LocalDate today) {
        LocalDate day = today.plusDays(1);
        while (day.getDayOfWeek().compareTo(DayOfWeek.TUESDAY) < 0 || day.getDayOfWeek().compareTo(DayOfWeek.THURSDAY) > 0) {
            day = day.plusDays(1);
        }
        return day;
    }

    private static String time(int seconds) {
        long minutes = Math.max(1, Math.round(seconds / 60.0));
        return minutes < 60 ? minutes + "분" : minutes / 60 + "시간 " + minutes % 60 + "분";
    }

    @PreDestroy
    void shutdown() {
        executor.shutdown();
    }
}