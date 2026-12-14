import type { Question } from '$lib/core/api/contracts';

export type DraftQuestion = {
  key: string;
  type: Question['type'];
  name: string;
  choices: { key: string; name: string }[];
  locked: boolean;
};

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
    choices: choices.map((choice) => ({ key: newKey(), name: choice.name })),
    locked
  };
}

export function questionPayload(questions: DraftQuestion[]): Question[] {
  return questions.map((question) => {
    const name = question.name.trim();
    if (question.type === 'CLOSE') {
      return {
        type: 'CLOSE',
        name,
        choices: question.choices.map((choice) => ({ name: choice.name.trim() }))
      };
    }
    return { type: question.type, name };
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

/** Stable field IDs survive question/choice insertion and removal. */
export function invalidQuestionFields(questions: DraftQuestion[]): string[] {
  return questions.flatMap((question) => [
    ...(!question.name.trim() ? [`title-${question.key}`] : []),
    ...(question.type === 'CLOSE' && question.choices.length === 0
      ? [`add-choice-${question.key}`]
      : []),
    ...(question.type === 'CLOSE'
      ? question.choices
          .filter((choice) => !choice.name.trim())
          .map((choice) => `choice-${choice.key}`)
      : [])
  ]);
}
