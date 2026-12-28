# 경기 전 코스 생성

`POST /api/itineraries/generate`는 선택한 경기, 도착·귀가 교통편, 장소별 체류시간과 구간별 이동시간으로 코스를 시간순 계산해 저장합니다. 장소 후보는 [`/api/course-place-candidates`](course-place-candidates.md)에서 조회할 수 있으며, 관광지·문화시설·행사 후보에는 TourAPI 결과가 포함됩니다.

## 요청

```http
POST /api/itineraries/generate
Content-Type: application/json
```

```json
{
  "gameId": "game-2026-09-20-001",
  "arrivalPlace": "대전역",
  "arrivalAt": "2026-09-20T12:00:00",
  "arrivalTrain": {
    "trainNumber": "001",
    "trainType": "KTX",
    "departureStation": "서울역",
    "departureAt": "2026-09-20T11:00:00",
    "arrivalStation": "대전역",
    "arrivalAt": "2026-09-20T12:00:00"
  },
  "departurePlace": "대전역",
  "departureAt": "2026-09-20T23:30:00",
  "returnTrain": {
    "trainNumber": "122",
    "trainType": "KTX",
    "departureStation": "대전역",
    "departureAt": "2026-09-20T23:30:00",
    "arrivalStation": "서울역",
    "arrivalAt": "2026-09-21T00:30:00"
  },
  "stadiumEntryBufferMinutes": 30,
  "finalLegToStadiumMinutes": 20,
  "stadiumToDepartureMinutes": 45,
  "postGameCrowdBufferMinutes": 30,
  "boardingBufferMinutes": 15,
  "travelMode": "PUBLIC_TRANSIT",
  "expectedGameDurationMinutes": 180,
  "preferences": ["FOOD", "CAFE"],
  "places": [
    {
      "placeId": "tour-api-content-id",
      "name": "한밭수목원",
      "address": "대전광역시 서구 둔산대로 169",
      "latitude": 36.366,
      "longitude": 127.388,
      "travelFromPreviousMinutes": 20,
      "stayDurationMinutes": 60,
      "mustVisit": true
    }
  ]
}
```

`places`는 방문 순서대로 전달합니다. 첫 장소의 `travelFromPreviousMinutes`는 도착 교통편 장소에서 첫 장소까지의 시간이며, `finalLegToStadiumMinutes`는 마지막 장소에서 경기장까지의 시간입니다. 장소가 없으면 마지막 구간 시간은 도착 장소에서 경기장까지로 사용합니다. 시간 단위는 분입니다.

`preferences`는 선택한 관광 성향 목록이며 생성된 일정에 저장되어 응답과 이후 조회에 포함됩니다. 장소 후보를 고르고 방문 순서를 정하는 기능은 수행하지 않으므로, 요청의 `places`에는 이미 선택한 후보를 전달합니다.

`arrivalTrain`과 `returnTrain`에는 선택한 왕편·귀가편 시간표를 전달합니다. 두 값은 선택 사항이며, 전달한 경우 열차 번호·종류·역·출발·도착 시각을 일정에 저장하고 응답 및 상세 조회에 포함합니다.

`expectedGameDurationMinutes`는 예상 경기 시간이며 생략하면 180분을 사용합니다. 응답의 `expectedGameEndAt`은 실제 종료 확정 시각이 아니며, `gameEndMayBeDelayed`와 경고를 통해 연장전 등으로 늦어질 수 있음을 알립니다.

## 실제 이동시간 기반 자동 순서 생성

`POST /api/itineraries/generate/optimized`는 이미 선택한 장소 후보 최대 8곳을 모두 방문하도록 구간별 실제 이동시간 합계가 가장 짧은 순서를 계산한 뒤 일정을 저장합니다. 장소 검색·추천은 하지 않습니다. 호출자는 공통 [`POST /api/travel-times`](travel-time.md) API로 구한 이동시간을 `travelTimes`에 전달합니다.

`travelTimes`에는 방향별 구간이 빠짐없이 있어야 합니다. `ARRIVAL`에서 각 후보까지, 각 후보에서 다른 후보까지, 각 후보에서 `STADIUM`까지의 시간입니다. 후보가 없으면 `ARRIVAL`에서 `STADIUM`까지 한 구간만 보냅니다. 분 단위 정수로 보내며, 공통 API가 초 단위로 반환한 시간은 분으로 올림해 전달합니다. 대중교통처럼 방향에 따라 시간이 다를 수 있으므로 역방향 구간은 별도로 조회합니다.

```json
{
  "gameId": "game-2026-09-20-001",
  "arrivalPlace": "대전역",
  "arrivalAt": "2026-09-20T12:00:00",
  "departurePlace": "대전역",
  "departureAt": "2026-09-20T23:30:00",
  "stadiumEntryBufferMinutes": 30,
  "stadiumToDepartureMinutes": 45,
  "postGameCrowdBufferMinutes": 30,
  "boardingBufferMinutes": 15,
  "travelMode": "PUBLIC_TRANSIT",
  "places": [
    {"placeId": "place-a", "name": "장소 A", "stayDurationMinutes": 60},
    {"placeId": "place-b", "name": "장소 B", "stayDurationMinutes": 45}
  ],
  "travelTimes": [
    {"fromPlaceId": "ARRIVAL", "toPlaceId": "place-a", "minutes": 20},
    {"fromPlaceId": "ARRIVAL", "toPlaceId": "place-b", "minutes": 15},
    {"fromPlaceId": "place-a", "toPlaceId": "place-b", "minutes": 12},
    {"fromPlaceId": "place-b", "toPlaceId": "place-a", "minutes": 18},
    {"fromPlaceId": "place-a", "toPlaceId": "STADIUM", "minutes": 25},
    {"fromPlaceId": "place-b", "toPlaceId": "STADIUM", "minutes": 10}
  ]
}
```

응답의 `places`는 계산된 방문 순서이며, 각 장소의 `travelFromPreviousMinutes`와 경기장까지 마지막 이동시간으로 도착·체류 시각을 계산합니다. 이동시간 구간이 누락되거나 중복되고, 후보 ID가 중복되거나 8곳을 넘으면 `INVALID_ITINERARY_PLAN_REQUEST`를 반환합니다. 이동시간이 같은 순서가 여러 개면 입력 후보 순서를 우선합니다.

## 저장된 코스 주변 장소 추천

저장된 일정의 장소 좌표를 기준으로 주변 후보를 조회하려면 일정 ID와 추천 카테고리를 전달합니다. 일정 응답 형식은 바뀌지 않으며, 이 API가 기존 코스 장소 후보 조회를 호출해 결과를 반환합니다.

```http
POST /api/itineraries/1/place-recommendations
Content-Type: application/json
```

```json
{
  "categories": ["CAFE", "FOOD"],
  "maxDistanceMeters": 1000,
  "limit": 20
}
```

`categories`는 필수이며 `FOOD`, `CAFE`, `CONVENIENCE_STORE`, `ACTIVITY`, `TOURIST_ATTRACTION`, `CULTURAL_FACILITY`, `FESTIVAL_EVENT`를 지원합니다. 거리와 개수는 선택 사항이며 생략하면 각각 1,000m와 30개를 사용합니다. `FESTIVAL_EVENT`를 요청하면 일정의 경기 날짜를 행사 날짜로 사용합니다.

저장된 장소 중 위도·경도가 있는 지점을 검색 기준으로 사용합니다. 기준 좌표가 10개를 넘으면 코스 앞뒤를 포함해 10개 지점을 고르게 선택합니다. 좌표가 있는 장소가 없으면 `INVALID_COURSE_PLACE_CANDIDATE_REQUEST`를 반환합니다. 응답은 [`/api/course-place-candidates`](course-place-candidates.md)와 같은 형식입니다.

## 저장된 일정 장소 편집

`PUT /api/itineraries/{id}/places`는 저장된 일정의 장소 전체 목록을 요청 배열 순서로 교체합니다. 원하는 최종 목록을 보내면 장소 추가·삭제·교체·재정렬과 체류시간 변경이 한 번에 적용되고, 편집 후 시간표가 다시 계산됩니다. `places: []`를 보내면 방문 장소를 모두 삭제합니다.

장소 편집은 저장된 왕편·귀가편 열차 선택을 유지합니다. `travelMode`에는 다시 계산할 이동수단을 전달하며, 생략하면 기존 이동수단을 유지합니다.

장소는 [`/api/course-place-candidates`](course-place-candidates.md)의 후보 정보를 사용하고, 각 구간 이동시간은 공통 [`POST /api/travel-times`](travel-time.md) API의 결과를 분 단위로 전달합니다. 이 편집 API는 Kakao를 직접 호출하지 않습니다. 공통 이동시간 API는 자동차·도보·대중교통 경로를 지원합니다. 첫 장소의 `travelFromPreviousMinutes`는 도착 장소에서 이동하는 시간이고, 나머지는 앞 장소에서 이동하는 시간입니다. 마지막 장소에서 경기장까지는 `finalLegToStadiumMinutes`로 전달합니다.

```http
PUT /api/itineraries/1/places
Content-Type: application/json
```

```json
{
  "stadiumEntryBufferMinutes": 30,
  "finalLegToStadiumMinutes": 20,
  "stadiumToDepartureMinutes": 45,
  "postGameCrowdBufferMinutes": 30,
  "boardingBufferMinutes": 15,
  "travelMode": "PUBLIC_TRANSIT",
  "expectedGameDurationMinutes": 180,
  "places": [
    {
      "placeId": "tour-api-content-id",
      "name": "한밭수목원",
      "address": "대전광역시 서구 둔산대로 169",
      "latitude": 36.366,
      "longitude": 127.388,
      "travelFromPreviousMinutes": 20,
      "stayDurationMinutes": 60,
      "mustVisit": true
    }
  ]
}
```

응답은 계산된 장소별 도착·출발 시각과 이동시간, 경기장 도착 예정시각, 경기 시작까지 여유, 경기장 출발 권장시각, `returnTransportBoardable` 탑승 가능 여부, 상태와 경고를 반환합니다. 시간이 부족하거나 귀가편을 탈 수 없는 입력도 저장을 차단하지 않고 원인 경고와 함께 계산 결과를 반환합니다. 일정 ID가 없으면 `ITINERARY_NOT_FOUND`, 필드 값이 유효하지 않으면 `VALIDATION_ERROR`를 반환합니다.

## 저장된 일정 전체 수정

`PUT /api/itineraries/{id}/plan`은 도착·귀가 장소와 시각, 선택 열차, 성향, 방문 장소를 한 번에 교체하고 코스 시간표를 다시 계산합니다. 도착·출발 시각은 서로 다른 날짜를 포함할 수 있으며, 출발 시각은 도착 시각보다 늦어야 합니다. 열차 정보는 선택 사항이고 `null`을 보내면 기존 열차 정보를 지웁니다. `places`는 이동시간을 포함한 최종 방문 목록이며 최대 8곳까지 전달합니다.

```http
PUT /api/itineraries/1/plan
Content-Type: application/json
```

```json
{
  "arrivalPlace": "대전역",
  "arrivalAt": "2026-09-20T13:00:00",
  "arrivalTrain": null,
  "departurePlace": "대전역",
  "departureAt": "2026-09-21T00:30:00",
  "returnTrain": null,
  "preferences": ["BREAD", "CULTURE"],
  "stadiumEntryBufferMinutes": 30,
  "finalLegToStadiumMinutes": 20,
  "stadiumToDepartureMinutes": 45,
  "postGameCrowdBufferMinutes": 30,
  "boardingBufferMinutes": 15,
  "travelMode": "PUBLIC_TRANSIT",
  "expectedGameDurationMinutes": 180,
  "places": [
    {
      "placeId": "place-1",
      "name": "한밭수목원",
      "address": "대전광역시 서구 둔산대로 169",
      "latitude": 36.366,
      "longitude": 127.388,
      "travelFromPreviousMinutes": 20,
      "stayDurationMinutes": 60,
      "mustVisit": true
    }
  ]
}
```

응답에는 변경된 교통편·성향과 재계산된 방문 시각, 경기장 도착 예정, 귀가 권장 시각, 상태 및 경고가 포함됩니다. 경기 입장이나 귀가가 촉박해도 일정을 저장하고 관련 경고를 반환합니다.

## 응답 계산

- `stadiumArrivalAt`: 장소 체류·이동시간과 마지막 경기장 이동시간의 누적값
- `gameStartSlackMinutes`: 경기 시작 시각과 경기장 도착 예정 시각 사이의 분
- `stadiumDepartureRecommendedAt`: 귀가 교통편 출발에서 역 이동·경기 후 혼잡·탑승 여유시간을 역산한 경기장 출발 권장시각
- `returnTransportBoardable`: 예상 경기 종료시각까지 기준으로 귀가 교통편 탑승 가능 여부
- `status`: `AMPLE`, `ADEQUATE`, `TIGHT`, `GAME_LATE_POSSIBLE`, `RETURN_CAUTION`
- `warnings`: 예상 종료 불확실성, 경기장 입장 여유 부족, 귀가편 위험 안내

입장 여유시간을 뺀 시간이 60분 이상이면 `AMPLE`, 15분 이상 60분 미만이면 `ADEQUATE`, 0분 이상 15분 미만이면 `TIGHT`, 0분 미만이면 `GAME_LATE_POSSIBLE`입니다. 예상 종료시각부터 권장 경기장 출발까지 60분 미만이면 `RETURN_CAUTION`이 우선하며, 다른 경고도 함께 반환합니다.

상태 표시는 각각 여유 있음, 적당함, 조금 촉박함, 경기 지각 가능, 귀가 주의를 뜻합니다.

시간이 부족해도 입력된 장소와 계산된 일정을 모두 반환합니다. 시간 초과 여부를 확인해 코스를 조정할 수 있도록 상태와 경고를 제공합니다.

## 기기 간 공통 원정 기록 목록

`GET /api/itineraries`는 모든 저장된 원정 기록을 생성 시각 내림차순, 같은 시각이면 ID 내림차순으로 반환합니다. 로그인이나 브라우저별 ID 없이 모든 접속자가 같은 공통 목록을 봅니다. 개인별 목록이 아니며 저장·수정한 내용도 공유됩니다. 기존 DB 기록도 자동 포함하고 삭제하거나 복사하지 않습니다.

각 항목은 `id`, `gameDate`, `gameStartTime`, `stadium`, `homeTeam`, `awayTeam`, `arrivalPlace`, `arrivalAt`, `arrivalStation`(선택 열차가 없으면 null)을 포함합니다. 장소·타임라인 등 상세 정보는 기존 `GET /api/itineraries/{id}`로 조회합니다. 기록이 없으면 빈 배열을 반환하며 `Cache-Control: no-store`를 사용합니다.

프론트는 목록 진입·새로고침 시 이 API를 다시 호출하고 같은 결과로 달력의 등록일도 표시합니다. 기존 브라우저 목록에서 제거한 기록도 서버에 남아 있다면 공통 목록에 표시됩니다. 이번 변경에는 삭제, 사용자별 권한, 실시간 푸시 기능을 추가하지 않습니다.
