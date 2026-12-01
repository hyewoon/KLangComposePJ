

# KLang(케이랑)- 외국인을 위한 한국어 단어 학습 앱 </br>     
### v1 :xml기반 프로젝트 v2:**Compose** 기반 프로젝트를 진행하고 있습니다.  
 (기존 프로젝트 확인은 <a href="https://github.com/hyewoon/KLangPJ">여기에서</a>)

<br> </br>
## 1️⃣ 프로젝트 개요

* **KLang** 은 외국인을 위한 한국어 단어 학습앱입니다.
* 학습 길잡이인 캐릭터 'K(케이)'😸와 함께 언어(Lang:랑)을 학습한다는 의미를 담은 **KLang(케이랑)** 을 앱의 이름으로 선정하였습니다.
* 신뢰할 수 있는 단어데이터베이스인 **'한국어기초사전'API**에서 제공하는 단어 정보와 예문을 학습 할 수 있습니다.
 <br> </br>

## 2️⃣ KLang 핵심기능

<table>
  <tr>
    <th>손글씨 인식</th>
    <th>오늘의 단어 학습</th>
    <th>단어 검색</th>
  </tr>
  <tr>
    <td ><p align="center"><img src="https://github.com/user-attachments/assets/844113af-b594-46f0-a4cb-b72194e018d0" width="220"/></p></td>
    <td><p align="center"><img src="https://github.com/user-attachments/assets/3a0322b5-3297-4cf0-93e6-bec056bb75bf" width="220"/></p></td>
    <td><p align="center"><img src="https://github.com/user-attachments/assets/aed37869-f626-4b9f-b1e1-30cbd4341eba" width="220"/></p>></td>
   </div>
  </tr>
  <tr>
    <td>손글씨를 입력하면 
     해당 한글 단어를 비교해서 보여줌</td>
    <td>예문, 듣기, 말하기, 쓰기로 학습하고 
     북마크로 나만의 단어장 만들기</td>
    <td>한국어기초사전 API로 상세 예문 확인</td>
  </tr>
</table>



<br> </br>
## 3️⃣3️ 기술적 과제 및 문제해결
### 1. ML Kit 자원 관리: 첫 진입·해제 후 인식 실패와 메모리 점유 해결
> 첫 진입·해제 후 인식 실패 해결, 메모리 약 160MB → 128MB 감소

<details>
<summary>자세히 보기</summary>

#### 문제
- 첫 진입 시 인식 결과를 받지 못하고, 재진입 후에야 정상 동작
- Compose 전환 후 백스택에 남은 ViewModel이 사용하지 않는 동안에도 자원 점유

#### 원인
- Recognizer가 없는 상태(준비 전, 해제 후)에서 인식 요청

#### 해결
1. 초기화를 ViewModel로 이동해 화면 재생성 시 반복 초기화 제거
2. 마지막 인식 후 5분 미사용 시 자동 해제, 인식할 때마다 타이머 재설정
3. 코드를 다시 검토하며 해제 후 재인식 실패 발견 → 인식 요청 시 준비될 때까지 대기

#### 검증
- 임계값을 30초로 조정해 Profiler로 확인: 약 160MB → 128MB

#### 관련 링크 
- [ML Kit 자원관리 ](https://app.notion.com/p/KLang-17e3551c1b2480efb83ac3e2536cc808)


</details>

### 2. 일회성 요청과 실시간 데이터를 구분한 Coroutines/Flow 적용
> 일회성 작업은 suspend, 계속 변하는 데이터는 Flow로 구분해 순차 요청과 실시간 반영을 구현

<details>
<summary>자세히 보기</summary>

#### 상황
- Room을 단일 진실 공급원(SSOT)으로 두고 "매일 새 단어 10개를 학습한다"는 정책 설계
- "마지막으로 학습한 기준 단어 조회 → 다음 10개 조회"를 순서대로 처리해야 했으나, Firestore 공식 문서의 콜백 방식으로는 두 요청이 중첩되는 구조
- 단어 목록에서 북마크한 단어가 새로고침 없이 내 단어장에 바로 반영되어야 함

#### 판단
- **Coroutines**: 처음부터 suspend 함수인 `await()`를 사용해 두 요청을 순차 처리하고, 에러 처리는 try-catch로 한 곳에서 처리
- 받아온 단어는 Room에 저장해 네트워크 상태와 관계없이 학습 가능
- **Flow**: 사용자 이벤트로 북마크가 Room에 저장될 때는 suspend 함수로, 내 단어장은 Room을 Flow로 구독

#### 적용 기준
| 구분 | 방식 | 예시 |
| --- | --- | --- |
| 사용자 이벤트에 대한 일회성 작업 | suspend | 단어 10개 조회, 북마크 추가·해제 |
| 계속 변하는 데이터 | Flow | 내 단어장 북마크 목록 |

#### 검증
- JUnit으로 UseCase 단위 테스트 작성
  - 10개의 단어가 Room에 저장되는지
  - 저장이 성공한 후 마지막으로 학습한 단어가 저장되는지

  #### 관련 코드
- [UseCase](https://github.com/hyewoon/KLangComposePJ/blob/main/domain/src/main/java/com/hye/domain/usecase/LoadStudyWordUseCase.kt)
- [Repository](https://github.com/hyewoon/KLangComposePJ/blob/main/data/src/main/java/com/hye/data/repository/FireStoreRepositoryImpl.kt)
- [UseCase 테스트](https://github.com/hyewoon/KLangComposePJ/blob/main/domain/src/test/java/com/hye/domain/usecase/LoadStudyWordUseCaseTest.kt)

</details>

### 3. 학습 단계를 고려한 동적 레이아웃
> 쓰기와 비교를 학습 단계로 나눠, 넓게 쓰는 경험과 비교 학습을 하나의 화면 흐름에 구현

<details>
<summary>자세히 보기</summary>

#### 상황
- 초기 손글씨 화면은 넓은 영역에 글씨를 쓰고, 인식 결과를 다이얼로그로 보여주는 구조
- 디자이너가 직접 쓴 글씨와 표준 글씨를 함께 비교하면 학습에 더 도움이 된다고 제안
- 화면을 나누면 쓰기 공간이 좁아지는 문제

#### 판단
- 쓰기와 비교를 하나의 기능 안의 서로 다른 학습 단계로 보고, 단계에 맞는 화면을 보여주기로 결정

#### 해결
- 쓰는 동안에는 넓은 쓰기 영역 유지
- 인식을 요청하면 쓰기 영역이 줄어들며 아래에 결과가 나타나도록 애니메이션 적용
  - XML: `MotionLayout`
  - Compose: 상태 값 + `animateContentSize()`

#### 결과
- 편하게 쓰는 경험과 표준 글씨와 비교하는 경험을 하나의 화면 흐름에 담음

</details>



<br> </br>
## 4️⃣ 아키텍쳐
 <img width="800" height="400" alt="image" src="https://github.com/user-attachments/assets/fcd13862-6fe2-4458-bbe6-6ac359f8cb9e" />



 
<br> </br>

## 5️⃣ 기술 스택
| Skills | 설명 |
|:---:|---|
| **Kotlin** | Kotlin 2.0 적용 |
| **Jetpack Compose** | 상태 기반 선언형 UI 구현, Layout Inspector로 불필요한 리컴포지션 확인 및 개선 |
| **Architecture** | MVVM + UI-Domain-Data Layer 분리, 의존성 역전 원칙 적용 (XML·Compose 버전에서 Domain·Data Layer 재사용) |
| **ViewModel & StateFlow** | UiState로 화면 상태를 통합 관리하고 UI와 State Holder 분리 |
| **Coroutines & Flow** | 비동기 처리, 데이터 특성에 따라 Flow와 suspend 함수를 구분해 적용 |
| **Hilt** | 의존성 주입 |
| **Room · Firestore** | Firestore의 학습 데이터를 Room에 저장하는 Offline First 구조 (SSOT) |
| **ML Kit Digital Ink** | 온디바이스 손글씨 인식, 생명주기에 맞춘 자원 초기화·해제 |




</br>




## ✨compose  회고

 **💡왜 컴포넌트를 쪼갤까?** </br>
 처음에는 '재사용성'정도를 생각했는데, **불필요한 recompostion을 방지** 하기 위해서 였습니다. </br>
 **상황**:   Card 내부에 있는 북마크 버튼을 클릭하면 카드 전체가 다시 그려짐(Layout Inspector로 확인)</br> 
 **개선** : 북마크 버튼 별도 컴포넌트로 분리/ UiState 전체를 넘기는 것이 아니라 필요한 속성만 넘기기</br>

 **💡Best Practice는?**</br>
 **파라미터는 필요한 것만 primitive 타입으로 넘기기**</br>
 객체 전체를 넘기면 필요한 속성이 아닌, 관련없는 다른 속성이 변경되어도 recompositon이 발생합니다.</br>

 **💡깨달은점**</br>
 화면을 단순히 xml에서 Compose로 바꾸는 것이 목표가 아니라. **Compose의 동작 원리를 이해하고 그에 맞게 설계**해야함을 깨달았습니다. </br>
 

 |기술 |적용사항 |
|------------------------|------|
| **Animation in Compose** |xml기반 프로젝트에서 MotionLayout을 이용해 애니메이션 효과를 준 것을 Compose Animation( setContentSize()) 통해 더 간결한 코드로 구현|
| **androidView</br>(Using Views in Compose)** |안드로이드 View를 상속받은 CustomView를 Compose에 적용하기 위해 AndroidView()활용 |
</br>



