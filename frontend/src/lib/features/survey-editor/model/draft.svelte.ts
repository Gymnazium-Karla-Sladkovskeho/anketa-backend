import type { Template, TemplateInput } from '$lib/core/api/contracts';
import { draftQuestion, questionPayload, questionsValid, type DraftQuestion } from './questions';

/** Name and questions being edited; shared by the survey and the template editor. */
export class DocumentDraft {
  name = $state('');
  questions = $state<DraftQuestion[]>([]);
  /** Set after the first attempt to save; fields show their errors from then on. */
  showErrors = $state(false);
  #baseline = $state('');

  readonly payload = $derived<TemplateInput>({
    name: this.name.trim(),
    questions: questionPayload(this.questions)
  });
  readonly dirty = $derived(JSON.stringify(this.payload) !== this.#baseline);
  readonly empty = $derived(
    this.payload.name === '' && this.payload.questions.every((question) => question.name === '')
  );
  readonly nameMissing = $derived(this.showErrors && this.payload.name === '');

  constructor(initial: Template | null = null, locked = false) {
    this.load(initial, locked);
  }

  /** Fills the form; without a template it starts with one empty question. */
  load(template: Template | null, locked = false) {
    this.name = template?.name ?? '';
    this.questions = template
      ? template.questions.map((question) => draftQuestion(question, locked))
      : [draftQuestion()];
    this.#baseline = JSON.stringify(this.payload);
  }

  validate(): boolean {
    this.showErrors = true;
    return this.payload.name !== '' && questionsValid(this.questions);
  }
}
