<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="ep" uri="http://examprep.com/tags" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageTitleKey" value="page.takeExam.title" scope="request"/>
<%@ include file="/WEB-INF/jsp/layout/header.jsp" %>
<fmt:message key="exam.questionOf" var="questionOfPattern"/>
<fmt:message key="exam.confirmSubmit" var="confirmSubmit"/>
<fmt:message key="exam.correct" var="feedbackCorrect"/>
<fmt:message key="exam.incorrect" var="feedbackIncorrect"/>
<fmt:message key="exam.correctAnswer" var="feedbackCorrectAnswer"/>
<fmt:message key="exam.explanation" var="feedbackExplanation"/>

<c:set var="examPostPath" value="${empty examPostPath ? '/user/exam' : examPostPath}"/>
<div id="examShell" class="exam-shell"
     data-ctx="<c:out value='${ctx}'/>"
     data-post-url="<c:out value='${ctx}${examPostPath}'/>"
     data-attempt-id="<c:out value='${attempt.id}'/>"
     data-deadline="<c:out value='${deadline}'/>"
     data-seconds-per-question="<c:out value='${secondsPerQuestion}'/>"
     data-show-intro="false"
     data-answer-fail-redirect="<c:out value='${ctx}/user/dashboard'/>"
     data-tracking-endpoint="<c:out value='${examPostPath}'/>"
     data-leave-count="${attempt.leaveCount}"
     data-reveal-after-each="${attempt.revealAfterEach}"
     data-feedback-correct="<c:out value='${feedbackCorrect}'/>"
     data-feedback-incorrect="<c:out value='${feedbackIncorrect}'/>"
     data-feedback-correct-answer="<c:out value='${feedbackCorrectAnswer}'/>"
     data-feedback-explanation="<c:out value='${feedbackExplanation}'/>">
<div class="exam-header">
    <h1><c:out value="${attempt.examTitle}"/></h1>
    <p class="exam-meta">
        <c:choose>
            <c:when test="${not empty examSections && examSections.size() > 1}">
                <fmt:message key="exam.sections"><fmt:param value="${examSections.size()}"/></fmt:message>
            </c:when>
            <c:when test="${not empty examSections}">
                <c:out value="${examSections[0]}"/>
            </c:when>
            <c:otherwise>
                <c:out value="${attempt.subjectName}"/>
            </c:otherwise>
        </c:choose>
        &middot; <fmt:message key="exam.questions"><fmt:param value="${questions.size()}"/></fmt:message>
    </p>
    <p class="exam-meta"><fmt:message key="exam.answersShown"><fmt:param>
        <fmt:message key="exam.reveal.${attempt.answerRevealMode}"/>
    </fmt:param></fmt:message></p>
    <p class="hint exam-integrity-note"><fmt:message key="exam.integrityNote"/></p>
    <p class="exam-section" id="exam-section"><c:out value="${empty questions[0].subjectName ? '' : questions[0].subjectName}"/></p>
    <p class="exam-progress" id="exam-progress"><fmt:message key="exam.questionOf"><fmt:param value="1"/><fmt:param value="${questions.size()}"/></fmt:message></p>
    <div class="timer-bar">
        <div class="timer-slot">
            <span class="timer-label"><fmt:message key="exam.questionTime"/></span>
            <span id="question-timer" class="timer-value">--:--</span>
        </div>
        <div class="timer-slot">
            <span class="timer-label"><fmt:message key="exam.examTime"/></span>
            <span id="timer" class="timer-value">--:--</span>
        </div>
    </div>
</div>

<form id="examForm" method="post" action="${ctx}${examPostPath}" class="exam-form"
      data-question-of="${questionOfPattern}" data-confirm-submit="${confirmSubmit}">
    <ep:csrf/>
    <input type="hidden" name="attemptId" value="${attempt.id}">
    <input type="hidden" name="action" value="submit">

    <c:forEach var="q" items="${questions}" varStatus="status">
        <c:set var="fb" value="${feedbackByQuestion[q.id]}"/>
        <div class="question-card${status.index == 0 ? '' : ' is-hidden'}${empty q.imageUrl ? '' : ' has-image'}"
             data-index="${status.index}"
             data-question-id="${q.id}"
             data-subject-name="<c:out value='${q.subjectName}'/>"
             data-has-image="${not empty q.imageUrl}"
             data-answered="${not empty fb ? '1' : '0'}">
            <p class="exam-section-label"><c:out value="${q.subjectName}"/></p>
            <h3><fmt:message key="exam.question"><fmt:param value="${status.index + 1}"/></fmt:message></h3>
            <p class="question-prompt"><c:out value="${q.prompt}"/></p>
            <c:set var="imageUrl" value="${q.imageUrl}"/>
            <fmt:message key="exam.imageAlt" var="imageAlt"><fmt:param value="${status.index + 1}"/></fmt:message>
            <c:set var="imageLoading" value="${status.index == 0 ? 'eager' : 'lazy'}"/>
            <%@ include file="/WEB-INF/jsp/partials/question-image.jsp" %>
            <%@ include file="/WEB-INF/jsp/partials/question-options.jsp" %>
            <div class="answer-feedback${empty fb ? ' is-hidden' : ''} ${not empty fb and fb.correct ? 'review-card correct' : ''}${not empty fb and !fb.correct ? 'review-card incorrect' : ''}"
                 data-feedback-for="${q.id}">
                <c:if test="${not empty fb}">
                    <p class="feedback-verdict">${fb.correct ? feedbackCorrect : feedbackIncorrect}</p>
                    <c:if test="${!fb.correct}">
                        <p><strong>${feedbackCorrectAnswer}</strong> ${fb.question.correctOption}
                            — ${fb.question.getOptionText(fb.question.correctOption)}</p>
                    </c:if>
                    <c:if test="${not empty fb.question.explanation}">
                        <p><strong>${feedbackExplanation}</strong> <c:out value="${fb.question.explanation}"/></p>
                    </c:if>
                </c:if>
            </div>
        </div>
    </c:forEach>

    <div class="exam-nav">
        <button type="button" id="prevBtn" class="btn btn-outline" disabled><fmt:message key="exam.previous"/></button>
        <button type="button" id="nextBtn" class="btn btn-primary"><fmt:message key="exam.next"/></button>
        <button type="submit" id="submitBtn" class="btn btn-primary btn-lg is-hidden">
            <fmt:message key="exam.submit"/>
        </button>
    </div>
</form>
</div>

<%@ include file="/WEB-INF/jsp/user/integrity-warning.jsp" %>

<script src="${ctx}/js/exam-tracking.js" defer></script>
<script src="${ctx}/js/question-image.js" defer></script>
<script src="${ctx}/js/exam-session.js" defer></script>

<%@ include file="/WEB-INF/jsp/layout/footer.jsp" %>
