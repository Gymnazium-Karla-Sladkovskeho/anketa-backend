import type { Question } from '$lib/core/api/contracts';

export type DraftQuestion = {
  key: string;
  type: Question['type'];
  name: string;
  /** No field in the editor yet; kept so that saving a template does not reset it. */
  mandatory: boolean;
  choices: { key: string; name: string }[];
  locked: boolean;
};

/** Limits of the backend (Template.kt, Question.kt); it rejects anything above them. */
export const MAX_QUESTIONS = 100;
export const MAX_CHOICES = 50;

let lastKey = 0;

/** Stable key for {#each}. crypto.randomUUID() is missing on plain http (e.g. a phone on the LAN). */
export function newKey(): string {
  return `q${++lastKey}`;
}

export function draftQuestion(question?: Question, locked = false): DraftQuestion {
  const choices = question?.type === 'CLOSE' ? question.choices : [{ name: '' }, { name: '' }];
  return {
    key: newKey(),
    type: question?.type ?? 'OPEN',
    name: question?.name ?? '',
    mandatory: question?.mandatory ?? false,
    choices: choices.map((choice) => ({ key: newKey(), name: choice.name })),
    locked
  };
}

export function questionPayload(questions: DraftQuestion[]): Question[] {
  return questions.map((question) => {
    const name = question.name.trim();
    const { mandatory } = question;
    if (question.type === 'CLOSE') {
      return {
        type: 'CLOSE',
        name,
        mandatory,
        choices: question.choices.map((choice) => ({ name: choice.name.trim() }))
      };
    }
    return { type: question.type, name, mandatory };
  });
}

export function questionsValid(questions: DraftQuestion[]): boolean {
  return (
    questions.length > 0 &&
    questions.every(
      (question) =>
        question.name.trim().length > 0 &&
        (question.type !== 'CLOSE' ||
          (question.choices.length > 0 &&
            question.choices.every((choice) => choice.name.trim().length > 0)))
    )
  );
}
