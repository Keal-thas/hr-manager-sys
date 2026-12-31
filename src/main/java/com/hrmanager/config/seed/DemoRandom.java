package com.hrmanager.config.seed;

import net.datafaker.Faker;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/** 演示数据共用一个随机源, 固定种子方便复现. */
final class DemoRandom {

    private final Random random;
    private final Faker faker;

    DemoRandom(long seed) {
        this.random = new Random(seed);
        this.faker = new Faker(Locale.CHINA, random);
    }

    boolean chance(int percent) {
        return random.nextInt(100) < percent;
    }

    int between(int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

    <T> T pick(List<T> items) {
        return items.get(random.nextInt(items.size()));
    }

    String personName() {
        return faker.name().lastName() + faker.name().firstName();
    }

    String mobilePhone() {
        return faker.phoneNumber().cellPhone();
    }
}
