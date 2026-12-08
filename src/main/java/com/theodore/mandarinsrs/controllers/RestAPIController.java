package com.theodore.mandarinsrs.controllers;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.theodore.mandarinsrs.entity.Card;
import com.theodore.mandarinsrs.entity.User;
import com.theodore.mandarinsrs.service.CardService;
import com.theodore.mandarinsrs.service.UserService;

import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/cards")
public class RestAPIController {

  private final CardService cardService;
  private final UserService userService;

  public RestAPIController(CardService cardService, UserService userService) {
    this.cardService = cardService;
    this.userService = userService;
  }

  @GetMapping("/{simplified}")
  public ResponseEntity<JsonNode> getWord(@PathVariable String simplified) {
    return cardService.findBySimplified(simplified)
        .map(body -> ResponseEntity.ok()
            .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
            .body(body))
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  /*@GetMapping("/random")
  public ResponseEntity<List<JsonNode>> random(@RequestParam(defaultValue = "20") int count, Authentication auth) {
    String username = auth.getName();
    User user = userService.findByUsername(username);
    int hsk = user.getHsk();
    List<JsonNode> all = cardService.findAll();
    int n = Math.max(1, Math.min(count, 100));
    List<JsonNode> copy = new ArrayList<>(all);
    Collections.shuffle(copy, ThreadLocalRandom.current());
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noStore()) 
        .body(copy.subList(0, n));
  }*/

  @GetMapping("/random")
  public ResponseEntity<List<JsonNode>> random(
          @RequestParam(defaultValue = "20") int count,
          Authentication auth) {

    int n = Math.max(1, Math.min(count, 100));
    List<JsonNode> all = cardService.findAll();
    String username = auth.getName();
    User user = userService.findByUsername(username);
    int UserHsk = user.getHsk();

    // One query: Map<simplified, ReviewRecord>
    Map<String, Card> reviews = cardService.findByUsername(username).stream()
            .collect(Collectors.toMap(Card::getWord, Function.identity()));
            
    ThreadLocalRandom rnd = ThreadLocalRandom.current();

    // min-heap keeps the n best keys
    PriorityQueue<Map.Entry<Double, JsonNode>> heap =
            new PriorityQueue<>(Comparator.comparingDouble(Map.Entry::getKey));

    for (JsonNode word : all) {
      int wordHsk = word.get("level").asInt();
      if (wordHsk > UserHsk) continue;
      String simplified = word.get("simplified").asString();
      double w = hskWeight(word.get("level").asInt(), UserHsk);

      Card r = reviews.get(simplified);
      if (r != null) {
          if (Boolean.TRUE.equals(r.isKnown())) {
              w *= 0.05;         // mastered - rarely resurface
          } else {
              w *= 2.0;          // seen but not known - boost (consolidate)
          }
      }
      if (w <= 0) continue;

      double key = Math.pow(rnd.nextDouble(), 1.0 / w);
      heap.offer(Map.entry(key, word));
      if (heap.size() > n) heap.poll();
    }

    List<JsonNode> picked = new ArrayList<>(heap.size());
    while (!heap.isEmpty()) picked.add(heap.poll().getValue());
    Collections.reverse(picked);   // highest key first

    return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(picked);
  }

  private static double hskWeight(int wordHsk, int userHsk) {
    int d = wordHsk - userHsk;          // + = harder than user, - = easier
    return switch (d) {
        case  0 -> 10.0;                // perfect: at level
        case -1 ->  6.0;                // consolidation / light review
        case  1 ->  4.0;                // mild challenge
        case -2 ->  3.0;                // older stuff
        case  2 ->  1.0;                // stretch
        default -> d < -2 ? 0.5 : 0.05; // too easy / too hard
    };
  }

  @GetMapping
  public List<JsonNode> getAll() {
    return cardService.findAll();
  }
}