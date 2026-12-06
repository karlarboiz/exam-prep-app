package com.examprep.service;

import com.examprep.dao.ExamDao;
import com.examprep.dao.QuestionDao;
import com.examprep.dao.SubjectDao;
import com.examprep.model.Exam;
import com.examprep.model.Question;
import com.examprep.model.Subject;
import com.examprep.util.CseSubjectOrder;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class AdminService {

    private final SubjectDao subjectDao = new SubjectDao();
    private final QuestionDao questionDao = new QuestionDao();
    private final ExamDao examDao = new ExamDao();

    public List<Subject> getAllSubjects() throws SQLException {
        return subjectDao.findAll();
    }

    public Optional<Subject> getSubject(Long id) throws SQLException {
        return subjectDao.findById(id);
    }

    public Subject createSubject(String name, String description, boolean professional, boolean subProfessional)
            throws SQLException {
        return subjectDao.create(name, description, professional, subProfessional);
    }

    public void updateSubject(Long id, String name, String description, boolean professional, boolean subProfessional)
            throws SQLException {
        subjectDao.update(id, name, description, professional, subProfessional);
    }

    public void deleteSubject(Long id) throws SQLException {
        subjectDao.delete(id);
    }

    public List<Question> getAllQuestions() throws SQLException {
        List<Question> questions = questionDao.findAll();
        CseSubjectOrder.sortQuestions(questions);
        return questions;
    }

    public List<Question> getQuestionsBySubject(Long subjectId) throws SQLException {
        return questionDao.findBySubjectId(subjectId);
    }

    public List<Question> getQuestions(Long subjectId, String batchFilter) throws SQLException {
        List<Question> questions;
        if (QuestionImportService.UNLABELED_FILTER.equals(batchFilter)) {
            questions = questionDao.findFiltered(subjectId, null, true);
        } else {
            String batchLabel = (batchFilter == null || batchFilter.isBlank()) ? null : batchFilter;
            questions = questionDao.findFiltered(subjectId, batchLabel, false);
        }
        if (subjectId == null) {
            CseSubjectOrder.sortQuestions(questions);
        }
        return questions;
    }

    public List<String> getBatchLabels() throws SQLException {
        return questionDao.listBatchLabels();
    }

    public Optional<Question> getQuestion(Long id) throws SQLException {
        return questionDao.findById(id);
    }

    public Question createQuestion(Question question) throws SQLException {
        return questionDao.create(question);
    }

    public void updateQuestion(Question question) throws SQLException {
        questionDao.update(question);
    }

    public void deleteQuestion(Long id) throws SQLException {
        questionDao.delete(id);
    }

    public int deleteQuestions(List<Long> ids) throws SQLException {
        List<Long> uniqueIds = uniqueIds(ids);
        if (uniqueIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one question to delete");
        }
        return questionDao.deleteByIds(uniqueIds);
    }

    private static List<Long> uniqueIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        Set<Long> unique = new LinkedHashSet<>();
        for (Long id : ids) {
            if (id != null) {
                unique.add(id);
            }
        }
        return List.copyOf(unique);
    }

    public List<Exam> getAllExams() throws SQLException {
        return examDao.findAll();
    }

    public Optional<Exam> getExam(Long id) throws SQLException {
        return examDao.findById(id);
    }

    public List<Question> getQuestionsForExamForm(List<Long> selectedIds) throws SQLException {
        List<Question> bank = getAllQuestions();
        if (selectedIds == null || selectedIds.isEmpty()) {
            return bank;
        }
        Map<Long, Question> remaining = new LinkedHashMap<>();
        for (Question question : bank) {
            remaining.put(question.getId(), question);
        }
        List<Question> ordered = new ArrayList<>();
        for (Long id : selectedIds) {
            Question question = remaining.remove(id);
            if (question != null) {
                ordered.add(question);
            }
        }
        ordered.addAll(remaining.values());
        return ordered;
    }

    public Exam createExam(Exam exam, List<Long> questionIds) throws SQLException {
        if (exam.isDiagnostic() || exam.isWeekly()) {
            if (exam.getQuestionsPerSubject() == null || exam.getQuestionsPerSubject() < 1) {
                exam.setQuestionsPerSubject(DiagnosticService.DEFAULT_QUESTIONS_PER_SUBJECT);
            }
        }
        Exam created = examDao.create(exam);
        if (exam.isDiagnostic()) {
            if (exam.isActive()) {
                examDao.deactivateOtherDiagnostics(created.getId());
            }
            return examDao.findById(created.getId()).orElse(created);
        }
        if (exam.isWeekly()) {
            if (exam.isActive()) {
                examDao.deactivateOtherWeeklies(created.getId());
            }
            return examDao.findById(created.getId()).orElse(created);
        }
        if (questionIds != null && !questionIds.isEmpty()) {
            examDao.setExamQuestions(created.getId(), groupExamQuestionIds(questionIds));
        }
        return examDao.findById(created.getId()).orElse(created);
    }

    public void updateExam(Exam exam, List<Long> questionIds) throws SQLException {
        if (exam.isDiagnostic() || exam.isWeekly()) {
            if (exam.getQuestionsPerSubject() == null || exam.getQuestionsPerSubject() < 1) {
                exam.setQuestionsPerSubject(DiagnosticService.DEFAULT_QUESTIONS_PER_SUBJECT);
            }
            examDao.update(exam);
            if (exam.isActive() && exam.isDiagnostic()) {
                examDao.deactivateOtherDiagnostics(exam.getId());
            }
            if (exam.isActive() && exam.isWeekly()) {
                examDao.deactivateOtherWeeklies(exam.getId());
            }
            examDao.setExamQuestions(exam.getId(), List.of());
            return;
        }
        examDao.update(exam);
        if (questionIds != null) {
            examDao.setExamQuestions(exam.getId(), groupExamQuestionIds(questionIds));
        }
    }

    /**
     * Practice exams store questions in CSE subtest blocks (Verbal → Numerical → …)
     * so examinees see an itemized category order like the real exam.
     */
    private List<Long> groupExamQuestionIds(List<Long> questionIds) throws SQLException {
        List<Long> unique = uniqueIds(questionIds);
        if (unique.isEmpty()) {
            return List.of();
        }
        return CseSubjectOrder.groupQuestionIds(unique, questionDao.findByIds(unique));
    }

    public void deleteExam(Long id) throws SQLException {
        examDao.delete(id);
    }

    public List<Long> getExamQuestionIds(Long examId) throws SQLException {
        return examDao.getQuestionIds(examId);
    }
}
