package com.hye.domain.usecase

import com.hye.domain.model.roomdb.TargetWordWithAllInfoEntity
import com.hye.domain.repository.roomdb.StudyRepository
import com.hye.domain.repository.firestore.FireStoreRepository
import com.hye.domain.result.AppResult
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

class LoadStudyWordUseCase(
    private val studyRepository: StudyRepository,
    private val firestoreRepository: FireStoreRepository,
    private val todayProvider: ()-> LocalDate = {LocalDate.now()}
) {

    private var lastInsertDate: String? = null

    suspend operator fun invoke(count: Int): AppResult<List<TargetWordWithAllInfoEntity>> {
        val today = todayProvider().format(DATE_FORMAT)
        val countLong = count.toLong()

        return try {
            //1. 캐시 확인
            if (lastInsertDate == today) {
                return studyRepository.getStudyWords(today)
            }

            //2. Room에 오늘 데이터가 있는지 확인
            val roomResult = studyRepository.getAllStudyWords()
            if(roomResult is AppResult.Failure) {
                return AppResult.Failure(roomResult.exception)
            }
            val todayData =
                (roomResult as AppResult.Success).data.filter { it.todayString == today }

            //오늘 날짜 해당하는 데이터 존재-> 그 값 가져오기
            if (todayData.isNotEmpty()) {
                lastInsertDate = today
                return studyRepository.getStudyWords(today)
            }
            //3. Firestore 조회를 먼저(실패하면 기존 데이터는 그대로 남음)
            val words = firestoreRepository.getStudyWordFromFireStore(countLong)//단어받아오기
            if (words.isEmpty()) {
                return AppResult.Success(emptyList())
            }

            //4. 조회가 성공한 뒤에 삭제 + 저장
            val deleteResult = studyRepository.deleteOldAndNonBookmarkedWords(today)
            if (deleteResult is AppResult.Failure) {
                return AppResult.Failure(deleteResult.exception)
            }
            val insertResult = studyRepository.insertStudyWords(words)
            if (insertResult is AppResult.Failure) {
                return AppResult.Failure(insertResult.exception)
            }
            //5.저장 성공 → 커서 보장(
            firestoreRepository.saveLastTargetCode(words.last().targetCode)

            lastInsertDate = today
            studyRepository.getStudyWords(today)
        } catch (e: CancellationException) {
            throw e                       // 취소는 삼키지 않고 다시 던짐
        } catch (e: Exception) {
            AppResult.Failure(e)
        }
    }

    companion object {
        private val DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.KOREA)
    }
}


