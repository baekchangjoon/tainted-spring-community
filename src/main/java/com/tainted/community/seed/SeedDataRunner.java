package com.tainted.community.seed;

import com.tainted.community.domain.Post;
import com.tainted.community.domain.PostRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

/**
 * profile 'seed' 에서만 동작. 고정 id 로 idempotent — 이미 존재하면 삽입하지 않는다.
 * peace_of_mind 시드 게시글 재현. 5개 카테고리에 걸쳐 약 12개.
 */
@Component
@Profile("seed")
public class SeedDataRunner implements CommandLineRunner {

    private final PostRepository postRepository;
    private final Clock clock;

    public SeedDataRunner(PostRepository postRepository, Clock clock) {
        this.postRepository = postRepository;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        // {id, userId, title, category, content, moodEmoji, nickname}
        String[][] seeds = new String[][] {
                {"seed-1", "user-seabird", "이직 준비가 너무 막막해요", "career",
                        "면접에서 계속 떨어지니 길을 잃은 기분이에요.", "😔", "길을잃은갈매기"},
                {"seed-2", "user-volcano", "분노를 어떻게 다스리죠", "mental",
                        "사소한 일에도 폭발 직전이라 스스로가 무서워요.", "😡", "폭발직전화산"},
                {"seed-3", "user-river", "연인과 자꾸 싸워요", "relationship",
                        "대화만 하면 다투게 됩니다. 제가 문제일까요?", "😢", "잔잔한강물"},
                {"seed-4", "user-cloud", "가족과 거리감이 느껴져요", "family",
                        "명절마다 마음이 무거워집니다.", "😟", "떠도는구름"},
                {"seed-5", "user-leaf", "오늘은 그냥 평범했어요", "daily",
                        "특별할 것 없는 하루지만 기록해 둡니다.", "🙂", "흔들리는나뭇잎"},
                {"seed-6", "user-seabird", "퇴사 후 공백기가 두려워요", "career",
                        "이력서 공백을 어떻게 설명해야 할지 모르겠어요.", "😰", "길을잃은갈매기"},
                {"seed-7", "user-volcano", "불면증이 심해졌어요", "mental",
                        "새벽까지 생각이 멈추질 않습니다.", "😪", "폭발직전화산"},
                {"seed-8", "user-river", "짝사랑을 고백할까요", "relationship",
                        "용기가 안 나서 몇 달째 망설이고 있어요.", "😶", "잔잔한강물"},
                {"seed-9", "user-cloud", "부모님 기대가 부담스러워요", "family",
                        "기대에 못 미칠까 늘 불안합니다.", "😞", "떠도는구름"},
                {"seed-10", "user-leaf", "산책하니 기분이 나아졌어요", "daily",
                        "햇살 좋은 날 걷는 게 작은 위로가 됩니다.", "😊", "흔들리는나뭇잎"},
                {"seed-11", "user-meadow", "번아웃이 온 것 같아요", "mental",
                        "아무것도 하고 싶지 않은 날이 늘었어요.", "😩", "마른들판"},
                {"seed-12", "user-meadow", "동료와의 갈등이 힘들어요", "career",
                        "협업이 매번 스트레스로 다가옵니다.", "😣", "마른들판"}
        };

        Instant now = Instant.now(clock);
        for (int i = 0; i < seeds.length; i++) {
            String[] s = seeds[i];
            String id = s[0];
            if (postRepository.existsById(id)) {
                continue;
            }
            Post post = new Post(id, s[1], s[2], s[3], s[4], s[5], s[6], 0, now);
            postRepository.save(post);
        }
    }
}
